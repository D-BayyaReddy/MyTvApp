"""Run with python server.py --demo for an isolated, persistent local gym."""
import argparse
import base64
import contextlib
import http.client
import json
import mimetypes
import os
from pathlib import Path
import sqlite3
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit, parse_qs
from urllib.request import Request, urlopen
from urllib.error import HTTPError
from domain import *

ROOT = Path(__file__).resolve().parent
GATE = threading.Condition()
DEMO = False
DB_PATH = ROOT / "demo.sqlite3"
DEMO_TOKENS = {}
DEMO_PASSWORDS = {}
ASSETS = ROOT / "demo-photos"

class Database:
    def __init__(self, conn, pg=False):
        self.conn, self.pg = conn, pg

    def run(self, sql, *args):
        return self.conn.execute(sql.replace("?","%s") if self.pg else sql,args)

    def rows(self, sql, *args):
        result = []
        for row in self.run(sql,*args):
            values = dict(row)
            for key,value in values.items():
                if isinstance(value,uuid.UUID):
                    values[key] = str(value)
                elif isinstance(value,datetime):
                    values[key] = stamp(value)
                elif isinstance(value,date):
                    values[key] = value.isoformat()
            result.append(values)
        return result

    def one(self, sql, *args):
        return next(iter(self.rows(sql,*args)),None)

@contextlib.contextmanager
def transaction(write=False):
    if DEMO:
        conn = sqlite3.connect(DB_PATH,timeout=15)
        conn.row_factory = sqlite3.Row
        conn.execute("pragma foreign_keys=on")
        conn.execute("begin immediate" if write else "begin")
    else:
        import psycopg
        from psycopg.rows import dict_row
        conn = psycopg.connect(os.environ["TRAINER_DATABASE_URL"],row_factory=dict_row,
            options="-c search_path=trainer,pg_catalog -c timezone=UTC")
        if not write:
            conn.execute("set transaction isolation level repeatable read read only")
    try:
        with conn:
            yield Database(conn,not DEMO)
    finally:
        conn.close()

def init_demo():
    with transaction(True) as db:
        if not db.one("select name from sqlite_master where type='table' and name='gyms'"):
            # DDL and fixtures form a single transaction.
            for sql in (ROOT/"schema.sql").read_text(encoding="utf-8").split(";"):
                if sql.strip():
                    db.run(sql)
            gym = uid()
            db.run("insert into gyms(id,name,timezone) values(?,?,?)",gym,"Sample gym","Asia/Kolkata")
            owner = uid()
            db.run("insert into gym_memberships(id,gym_id,user_id,role) values(?,?,?,'owner')",owner,gym,uid())
            actor = db.one("select * from gym_memberships where id=?",owner)
            for i,name in enumerate(("Arjun","Priya","Rahul")):
                operate(db,actor,dict(action="add",name=name,user=uid()))
                t = db.one("select trainer_id from trainer_profiles where name=?",name)["trainer_id"]
                def op(action,**args):
                    operate(db,actor,dict(action=action,trainer=t,**args))
                op("profile",speciality=("Strength","Mobility","Conditioning")[i],zone=("Strength floor","Studio","Cardio floor")[i])
                for day in range(7):
                    op("shift",weekday=day,starts="09:00",ends="18:00")
                op("client",name="Sample member "+str(i+1))
                client = db.one("select id from clients where trainer_id=?",t)["id"]
                if i==0:
                    op("consent",client=client,consent=True,alias="Tharun")
                now = datetime.now(UTC)
                op("schedule",client=client,starts=stamp(now),ends=stamp(now+timedelta(minutes=45)))
                if i!=2:
                    op("check_in")
                if i==0:
                    op("start",session=db.one("select id from personal_training_sessions where trainer_id=?",t)["id"])
                if i==1:
                    op("status",status="ON_BREAK",expected=stamp(now+timedelta(minutes=15)))
        for role in ("owner","trainer"):
            account = db.one("select user_id from gym_memberships where role=? order by id limit 1",role)
            password = secrets.token_urlsafe(10)
            DEMO_PASSWORDS[role]=(password,account["user_id"])
            print(f"Demo sign-in   {role}   {password}",flush=True)

def cloud(path, method="GET", payload=None, token=None, asset=False, mime="application/json"):
    key = os.environ["SUPABASE_SERVICE_KEY" if asset else "SUPABASE_PUBLISHABLE_KEY"]
    headers = {"apikey":key,"Content-Type":mime}
    if token:
        headers["Authorization"]="Bearer "+token
    elif asset and not key.startswith("sb_secret_"):
        headers["Authorization"]="Bearer "+key
    req = Request(os.environ["SUPABASE_URL"].rstrip("/")+path,data=payload,headers=headers,method=method)
    try:
        with urlopen(req,timeout=12) as r:
            return r.read()
    except HTTPError as err:
        if err.code in (400,401,403) and path.startswith("/auth/"):
            raise PermissionError() from err
        raise

def staff(db, token):
    if DEMO:
        user = DEMO_TOKENS.get(token)
    else:
        user = json.loads(cloud("/auth/v1/user",token=token)).get("id") if token else None
    if db.pg and user:
        db.run("select set_config('trainer.user_id',?,true)",user)
    actor = db.one("select * from gym_memberships where user_id=?",user) if user else None
    if not actor:
        raise PermissionError()
    return actor

def paired(db, token):
    if db.pg:
        db.run("select set_config('trainer.token_hash',?,true)",digest(token))
    device = db.one("select id,gym_id,preferences from tv_devices where token_hash=?",digest(token))
    if not device:
        raise PermissionError()
    return device

def panel(db, actor):
    gym = actor["gym_id"]
    admin = actor["role"] in ("owner","admin")
    trainers = db.rows("""select t.id,t.active,t.visible,t.membership_id,p.name,p.speciality,p.zone,p.designation,p.certifications,
      s.status,s.expected from trainers t join trainer_profiles p on p.trainer_id=t.id join trainer_status s on s.trainer_id=t.id
      where t.gym_id=? order by p.name""",gym)
    if not admin:
        trainers = [t for t in trainers if t["membership_id"]==actor["id"] and t["active"]]
    for t in trainers:
        tid=t["id"]
        for key,sql in {
            "sessions":"select s.*,c.name as client from personal_training_sessions s join clients c on c.id=s.client_id where s.trainer_id=? order by start_at",
            "clients":"select c.id,c.name,p.consent,p.alias from clients c left join client_display_preferences p on p.client_id=c.id where c.trainer_id=?",
            "shifts":"select weekday,starts,ends from trainer_shifts where trainer_id=? order by weekday,starts",
            "attendance":"select id,check_in,check_out from trainer_attendance where trainer_id=? order by check_in desc limit 90",
            "leave":"select id,starts,ends,approved from trainer_leave where trainer_id=? order by starts desc"
        }.items():
            t[key]=db.rows(sql,tid)
    result=dict(role=actor["role"],trainers=trainers,demo=DEMO,**db.one("select timezone,operating_hours from gyms where id=?",gym))
    if admin:
        result["devices"]=db.rows("""select d.id,d.name,d.preferences,o.config from tv_devices d left join overlay_settings o on o.device_id=d.id where d.gym_id=?""",gym)
        result["audit"]=db.rows("select actor,action,target,created from administrative_audit_logs where gym_id=? order by created desc limit 100",gym)
    return result

class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args):
        pass

    def reply(self,data,status=200,mime="application/json"):
        payload = data if isinstance(data,bytes) else json.dumps(data).encode()
        self.send_response(status)
        self.send_header("Content-Type",mime)
        self.send_header("Cache-Control","no-store")
        self.send_header("X-Content-Type-Options","nosniff")
        self.send_header("Content-Length",str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def handle_api(self):
        url = urlsplit(self.path)
        path = url.path
        token = self.headers.get("Authorization","").removeprefix("Bearer ")
        if self.command=="GET" and path in ("/","/app.js","/style.css","/fit-forge.jpg"):
            name = "index.html" if path=="/" else path[1:]
            return self.reply((ROOT/"web"/name).read_bytes(),mime=mimetypes.guess_type(name)[0]+"; charset=utf-8")
        if self.command=="GET" and path=="/api/config":
            return self.reply({"demo":DEMO})
        if self.command=="POST":
            length=int(self.headers.get("Content-Length",0))
            require(0<length<=2200000,"Invalid request size")
            data=json.loads(self.rfile.read(length))
            if path in ("/api/login","/api/refresh"):
                if DEMO:
                    entry=DEMO_PASSWORDS.get(data.get("email"))
                    if not entry or not secrets.compare_digest(entry[0],str(data.get("password",""))):
                        raise PermissionError()
                    token=secrets.token_urlsafe(32)
                    DEMO_TOKENS[token]=entry[1]
                    return self.reply({"access_token":token})
                kind="password" if path.endswith("login") else "refresh_token"
                return self.reply(cloud("/auth/v1/token?grant_type="+kind,"POST",json.dumps(data).encode()))
            with transaction(True) as db:
                if path=="/api/pair":
                    code=field(data,"code")
                    token=secrets.token_urlsafe(32)
                    ok = db.one("select trainer.redeem(?,?) as ok",digest(code),digest(token))["ok"] if db.pg else db.run("update tv_devices set pairing_hash=null,token_hash=? where pairing_hash=? and expires>?",digest(token),digest(code),stamp()).rowcount==1
                    if not ok:
                        raise PermissionError()
                    result={"token":token}
                elif path=="/api/action":
                    actor=staff(db,token)
                    if data.get("action")=="photo":
                        if actor["role"] not in ("owner","admin"):
                            raise PermissionError()
                        photo=base64.b64decode(field(data,"image",2100000),validate=True)
                        require(photo.startswith(bytes.fromhex("ffd8ff")) and len(photo)<=1500000,"Use a JPEG under 1.5 MB")
                        key=str(actor["gym_id"])+"/"+uid()+".jpg"
                        if DEMO:
                            target=ASSETS/key
                            target.parent.mkdir(parents=True,exist_ok=True)
                            target.write_bytes(photo)
                        else:
                            cloud("/storage/v1/object/trainer-photos/"+key,"POST",photo,asset=True,mime="image/jpeg")
                        data=dict(action="profile",trainer=data.get("trainer"),photo="/photos/"+key)
                    result=operate(db,actor,data)
                else:
                    return self.reply({},404)
            with GATE:
                GATE.notify_all()
            return self.reply(result)
        if path=="/api/display":
            since=parse_qs(url.query).get("since",[None])[0]
            # Recheck authority and day on every heartbeat, including after revocation.
            for attempt in range(13):
                with GATE:
                    with transaction() as db:
                        device=paired(db,token)
                        revision=db.one("select revision from gyms where id=?",device["gym_id"])["revision"]
                        if str(revision)!=since or attempt==12:
                            result=board(db,device,DEMO)
                            result["preferences"]=json.loads(device["preferences"])
                            return self.reply(result)
                    GATE.wait(2)
        with transaction() as db:
            if path=="/api/panel":
                return self.reply(panel(db,staff(db,token)))
            if path.startswith("/photos/"):
                device=paired(db,token)
                require(db.one("""select t.id from trainers t join trainer_profiles p on p.trainer_id=t.id
                    where t.gym_id=? and t.active and t.visible and p.photo=?""",device["gym_id"],path),"Unknown profile")
                gym,name=path[8:].split("/")
                require(str(uuid.UUID(gym))==gym and str(uuid.UUID(name[:-4]))+".jpg"==name,"Invalid asset")
                img=(ASSETS/gym/name).read_bytes() if DEMO else cloud("/storage/v1/object/authenticated/trainer-photos/"+gym+"/"+name,asset=True)
                return self.reply(img,mime="image/jpeg")
        self.reply({},404)

    def dispatch(self):
        try:
            self.handle_api()
        except (BrokenPipeError,ConnectionResetError):
            pass
        except PermissionError:
            self.reply({"error":"Sign-in or authorisation required"},403)
        except (ValueError,KeyError,TypeError,sqlite3.IntegrityError) as err:
            self.reply({"error":str(err)},400)
        except Exception as err:
            print(type(err).__name__,flush=True)
            self.reply({"error":"Request could not be completed"},503)
    do_POST=dispatch
    do_GET=dispatch

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("--demo",action="store_true")
    parser.add_argument("--port",type=int,default=8765)
    args=parser.parse_args()
    DEMO=args.demo
    if DEMO:
        init_demo()
    else:
        for key in ("TRAINER_DATABASE_URL","SUPABASE_URL","SUPABASE_PUBLISHABLE_KEY","SUPABASE_SERVICE_KEY","SUPABASE_REALTIME_JWT"):
            require(os.environ.get(key),"Configure "+key)
        from realtime_listener import listen
        threading.Thread(target=listen,args=(GATE,),daemon=True).start()
    print(f"Trainer Connect   http://127.0.0.1:{args.port}",flush=True)
    ThreadingHTTPServer(("127.0.0.1",args.port),Handler).serve_forever()

