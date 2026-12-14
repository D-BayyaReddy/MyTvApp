"""Shared transactional operations for Trainer Connect and the TV display."""
import hashlib
import json
import secrets
import uuid
from datetime import date, datetime, time, timedelta, timezone
from zoneinfo import ZoneInfo

UTC = timezone.utc
ACTIVE = ("IN_PROGRESS", "PAUSED")
PUBLIC_LABEL = "Personal Training Session"
STATUSES = {"AVAILABLE","IN_SESSION","ON_BREAK","BUSY","AWAY","ABSENT","OFF_DUTY","ON_LEAVE","UNKNOWN"}

def uid():
    return str(uuid.uuid4())

def stamp(dt=None):
    return (dt or datetime.now(UTC)).astimezone(UTC).isoformat()

def instant(value):
    dt = datetime.fromisoformat(str(value))
    if dt.tzinfo is None:
        raise ValueError("Include a time zone")
    return dt

def gym_zone(name):
    if name == "UTC":
        return UTC
    if name == "Asia/Kolkata":
        return timezone(timedelta(hours=5, minutes=30))
    return ZoneInfo(name)

def digest(value):
    return hashlib.sha256(value.encode()).hexdigest()

def require(condition, message):
    if not condition:
        raise ValueError(message)

def field(data, key, limit=120):
    value = str(data.get(key) or "").strip()
    require(0 < len(value) <= limit, "Check " + key)
    return value

def board(db, device, demo=False, clock=None):
    gym = device["gym_id"]
    now = clock or datetime.now(UTC)
    info = db.one("select timezone,revision from gyms where id=?", gym)
    zone = gym_zone(info["timezone"])
    day = now.astimezone(zone).date()
    start = stamp(datetime.combine(day,time.min,zone))
    end = stamp(datetime.combine(day + timedelta(days=1),time.min,zone))
    trainers = db.rows("""select t.id,p.name,p.designation,p.speciality,p.photo,p.zone,p.certifications,
        s.status,s.updated,s.expected,s.message,
        exists(select 1 from trainer_attendance a where a.trainer_id=t.id and a.check_in<? and (a.check_out is null or a.check_out>?)) present,
        exists(select 1 from trainer_leave l where l.trainer_id=t.id and approved and starts<=? and ends>=?) on_leave
        from trainers t join trainer_profiles p on p.trainer_id=t.id join trainer_status s on s.trainer_id=t.id
        where t.gym_id=? and t.active and t.visible order by p.name,t.id""",end,start,str(day),str(day),gym)
    schedules = db.rows("""select s.trainer_id,s.start_at as start,s.end_at as "end",s.state,s.actual,s.finished,s.estimate,
        case when p.consent then coalesce(nullif(p.alias,''),?) else ? end label
        from personal_training_sessions s left join client_display_preferences p on p.client_id=s.client_id
        where s.gym_id=? and ((s.start_at>=? and s.start_at<?) or (s.finished>=? and s.finished<?)
        or s.state in ('IN_PROGRESS','PAUSED')) order by s.start_at,s.id""",PUBLIC_LABEL,PUBLIC_LABEL,gym,start,end,start,end)
    shifts = db.rows("select trainer_id,starts,ends from trainer_shifts where gym_id=? and weekday=? order by starts",gym,day.weekday())
    for t in trainers:
        t["sessions"] = [{k:v for k,v in s.items() if k!="trainer_id"} for s in schedules if s["trainer_id"]==t["id"]]
        t["shifts"] = [s["starts"]+" – "+s["ends"] for s in shifts if s["trainer_id"]==t["id"]]
        t["present"] = bool(t["present"])
        if t.pop("on_leave") and t["status"] in ("UNKNOWN","OFF_DUTY"):
            t["status"] = "ON_LEAVE"
    settings = db.one("select config from overlay_settings where gym_id=? and device_id=?",gym,device["id"])
    return dict(timezone=info["timezone"],updated=stamp(now),revision=info["revision"],demo=demo,trainers=trainers,
                overlays=json.loads(settings["config"]) if settings else {})

def operate(db, actor, data):
    gym, role = actor["gym_id"], actor["role"]
    admin = role in ("owner","admin")
    action = field(data,"action")
    # Serialize competing writers, including checkout versus start, on both adapters.
    db.run("update gyms set revision=revision+1 where id=?",gym)
    tid = data.get("trainer")
    now = datetime.now(UTC)
    at = stamp(now)
    result = {}
    if action in ("pair","overlay","hours","add","device_off","device_preferences"):
        if not admin:
            raise PermissionError()
        if action == "pair":
            code = secrets.token_urlsafe(12)
            db.run("insert into tv_devices(id,gym_id,name,pairing_hash,expires) values(?,?,?,?,?)",
                   uid(),gym,field(data,"name"),digest(code),stamp(now+timedelta(minutes=10)))
            result = {"code":code}
        elif action == "hours":
            hours = data["hours"]
            require(isinstance(hours,dict),"Enter operating hours by day")
            db.run("update gyms set operating_hours=? where id=?",json.dumps(hours),gym)
        elif action == "add":
            tid = uid()
            membership = None
            if data.get("user"):
                membership = uid()
                db.run("insert into gym_memberships(id,gym_id,user_id,role) values(?,?,?,?)",membership,gym,str(uuid.UUID(data["user"])),"trainer")
            db.run("insert into trainers(id,gym_id,membership_id) values(?,?,?)",tid,gym,membership)
            db.run("insert into trainer_profiles(trainer_id,gym_id,name) values(?,?,?)",tid,gym,field(data,"name"))
            db.run("insert into trainer_status(trainer_id,gym_id,status,updated) values(?,?,?,?)",tid,gym,"UNKNOWN",at)
        else:
            device = db.one("select id from tv_devices where id=? and gym_id=?",field(data,"device"),gym)
            require(device,"Unknown TV")
            if action == "device_off":
                db.run("update tv_devices set token_hash=null,pairing_hash=null where id=?",device["id"])
            elif action == "device_preferences":
                prefs=data["preferences"]
                require(isinstance(prefs,dict) and set(prefs)<={"videos","education"} and all(type(v)==bool for v in prefs.values()),"Use true or false for videos and education")
                db.run("update tv_devices set preferences=? where id=?",json.dumps(data["preferences"]),device["id"])
            else:
                config = data["config"]
                require(isinstance(config,dict),"Invalid settings")
                for key,low,high in (("interval",15,600),("duration",3,30),("cooldown",15,3600)):
                    require(low <= int(config.get(key,60 if key!="duration" else 10)) <= high,key)
                require(config.get("duration",10)<config.get("interval",60),"Duration must be shorter than interval")
                require(set(config.get("statuses",[]))<=STATUSES and set(config.get("screens",[]))<={"Home","Video","Live Gym","Exercise","Education","Signage"},"Invalid filters")
                require(config.get("position","left") in ("left","right"),"Invalid position")
                if config.get("broadcast"):
                    require(db.one("select id from trainers where gym_id=? and id=?",gym,config["broadcast"]),"Unknown trainer")
                    config["sequence"] = uid()
                db.run("""insert into overlay_settings(device_id,gym_id,config) values(?,?,?)
                    on conflict(device_id) do update set config=excluded.config""",device["id"],gym,json.dumps(config))
    else:
        trainer = db.one("select * from trainers where gym_id=? and id=?",gym,tid)
        if not trainer or not (admin or (trainer["active"] and trainer["membership_id"]==actor["id"])):
            raise PermissionError()
        admin_actions = {"client","consent","schedule","reschedule","cancel","no_show","shift","approve","visibility","absent","attendance","role"}
        if action in admin_actions and not admin:
            raise PermissionError()
        active = db.one("select * from personal_training_sessions where trainer_id=? and state in ('IN_PROGRESS','PAUSED')",tid)
        present = db.one("select id from trainer_attendance where trainer_id=? and check_out is null",tid)
        next_status = None
        expected = stamp(instant(data["expected"])) if data.get("expected") else None
        if expected:
            require(instant(expected)>now,"Expected return must be in the future")
        if action == "check_in":
            require(not present,"Already checked in")
            db.run("insert into trainer_attendance(id,gym_id,trainer_id,check_in) values(?,?,?,?)",uid(),gym,tid,at)
            next_status = "AVAILABLE"
        elif action in ("check_out","absent","status"):
            require(not active,"Finish the active session first")
            if action == "status":
                next_status = field(data,"status")
                allowed = {"AVAILABLE","BUSY","AWAY","ON_BREAK"}
                require(next_status in (STATUSES-{"IN_SESSION"} if admin else allowed),"Invalid next status")
                require(present or (admin and next_status not in allowed),"Check in first")
            else:
                require(action=="absent" or present,"Check in first")
                next_status = "ABSENT" if action=="absent" else "OFF_DUTY"
                db.run("update trainer_attendance set check_out=? where trainer_id=? and check_out is null",at,tid)
        elif action in ("start","pause","resume","complete","cancel","no_show","reschedule"):
            s = db.one("select * from personal_training_sessions where id=? and gym_id=? and trainer_id=?",field(data,"session"),gym,tid)
            require(s,"Unknown session")
            state = s["state"]
            sid = s["id"]
            if action == "start":
                require(present and not active and state=="SCHEDULED","Check attendance and current session")
                db.run("update personal_training_sessions set state='IN_PROGRESS',actual=?,estimate=? where id=?",at,stamp(now+timedelta(minutes=s["duration"])),sid)
                next_status = "IN_SESSION"
            elif action in ("pause","resume"):
                require(state==("IN_PROGRESS" if action=="pause" else "PAUSED"),"Session state changed")
                if action=="pause":
                    db.run("update personal_training_sessions set state='PAUSED',paused_at=? where id=?",at,sid)
                else:
                    estimate = instant(s["estimate"]) + (now-instant(s["paused_at"]))
                    db.run("update personal_training_sessions set state='IN_PROGRESS',estimate=?,paused_at=null where id=?",stamp(estimate),sid)
            elif action == "complete":
                require(state in ACTIVE,"Session is not active")
                next_status = field(data,"status")
                require(next_status in ("AVAILABLE","BUSY","AWAY","ON_BREAK"),"Choose a next status")
                db.run("update personal_training_sessions set state='COMPLETED',finished=?,paused_at=null where id=?",at,sid)
            else:
                require(state=="SCHEDULED","Only scheduled sessions can be changed")
                if action == "reschedule":
                    start,end,duration = timing(data)
                    db.run("update personal_training_sessions set start_at=?,end_at=?,duration=? where id=?",start,end,duration,sid)
                else:
                    db.run("update personal_training_sessions set state=? where id=?","CANCELLED" if action=="cancel" else "NO_SHOW",sid)
            db.run("update personal_training_sessions set updated=? where id=?",at,sid)
        elif action == "client":
            cid = uid()
            db.run("insert into clients(id,gym_id,trainer_id,name) values(?,?,?,?)",cid,gym,tid,field(data,"name"))
        elif action in ("consent","schedule"):
            cid = field(data,"client")
            require(db.one("select id from clients where gym_id=? and trainer_id=? and id=?",gym,tid,cid),"Unknown assigned client")
            if action == "consent":
                db.run("""insert into client_display_preferences(client_id,gym_id,consent,alias) values(?,?,?,?)
                    on conflict(client_id) do update set consent=excluded.consent,alias=excluded.alias""",
                    cid,gym,data.get("consent") is True,field(data,"alias",40) if data.get("consent") is True else None)
            else:
                start,end,duration = timing(data)
                db.run("""insert into personal_training_sessions(id,gym_id,trainer_id,client_id,start_at,end_at,duration,state)
                    values(?,?,?,?,?,?,?,'SCHEDULED')""",uid(),gym,tid,cid,start,end,duration)
        elif action == "profile":
            for key in ("name","speciality","zone","designation","certifications","photo"):
                if key in data:
                    if key in ("certifications","designation","photo") and not admin:
                        raise PermissionError()
                    if key=="photo":
                        require(data[key].startswith("/photos/"+str(gym)+"/"),"Upload a gym profile photo")
                    db.run(f"update trainer_profiles set {key}=? where trainer_id=?",field(data,key) if key=="name" else str(data[key])[:250],tid)
        elif action == "shift":
            weekday = int(data["weekday"])
            start,end = time.fromisoformat(data["starts"]),time.fromisoformat(data["ends"])
            require(start!=end,"Shift times must differ")
            db.run("insert into trainer_shifts(id,gym_id,trainer_id,weekday,starts,ends) values(?,?,?,?,?,?)",uid(),gym,tid,weekday,start.isoformat(timespec="minutes"),end.isoformat(timespec="minutes"))
        elif action == "leave":
            start,end = date.fromisoformat(data["starts"]),date.fromisoformat(data["ends"])
            db.run("insert into trainer_leave(id,gym_id,trainer_id,starts,ends) values(?,?,?,?,?)",uid(),gym,tid,str(start),str(end))
        elif action == "approve":
            require(db.run("update trainer_leave set approved=true where id=? and trainer_id=?",field(data,"leave"),tid).rowcount==1,"Unknown leave")
        elif action == "visibility":
            require(not active or data["active"],"Finish the active session first")
            db.run("update trainers set visible=?,active=? where id=?",data["visible"] is True,data["active"] is True,tid)
        elif action == "attendance":
            start = stamp(instant(data["starts"]))
            end = stamp(instant(data["ends"])) if data.get("ends") else None
            require(not active or end is None or present and present["id"]!=data.get("attendance"),"Finish the active session before correcting checkout")
            require(db.run("update trainer_attendance set check_in=?,check_out=? where trainer_id=? and id=?",start,end,tid,field(data,"attendance")).rowcount==1,"Unknown attendance")
        elif action == "role":
            if role!="owner":
                raise PermissionError()
            new = field(data,"role")
            require(new in ("admin","trainer"),"Invalid staff role")
            require(db.run("update gym_memberships set role=? where id=? and gym_id=? and role!='owner'",new,trainer["membership_id"],gym).rowcount==1,"No eligible staff account")
        else:
            raise ValueError("Unknown action")
        if next_status:
            db.run("update trainer_breaks set ends=? where trainer_id=? and ends is null",at,tid)
            if next_status=="ON_BREAK":
                db.run("insert into trainer_breaks(id,gym_id,trainer_id,starts,expected) values(?,?,?,?,?)",uid(),gym,tid,at,expected)
            db.run("update trainer_status set status=?,expected=?,message=?,updated=? where trainer_id=?",next_status,expected,str(data.get("message",""))[:100] or None,at,tid)
            db.run("insert into trainer_status_history(id,gym_id,trainer_id,status,updated) values(?,?,?,?,?)",uid(),gym,tid,next_status,at)
    db.run("insert into administrative_audit_logs(id,gym_id,actor,action,target) values(?,?,?,?,?)",uid(),gym,actor["user_id"],action,tid)
    return result

def timing(data):
    start,end = instant(data["starts"]),instant(data["ends"])
    minutes = int((end-start).total_seconds()//60)
    require(0 < minutes <= 1440,"Choose a duration of 1–1440 minutes")
    return stamp(start),stamp(end),minutes

