import contextlib
import io
import json
from pathlib import Path
import tempfile
import threading
import unittest
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request,urlopen
from urllib.error import HTTPError

import server
from domain import *

class Workflows(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        server.DEMO=True
        server.DB_PATH=Path(self.tmp.name)/"test.db"
        with contextlib.redirect_stdout(io.StringIO()):
            server.init_demo()
        self.http=server.ThreadingHTTPServer(("127.0.0.1",0),server.Handler)
        self.thread=threading.Thread(target=self.http.serve_forever,daemon=True)
        self.thread.start()
        self.addCleanup(self.http.server_close)
        self.addCleanup(self.http.shutdown)
        self.owner=self.req("login",dict(email="owner",password=server.DEMO_PASSWORDS["owner"][0]))["access_token"]
        self.staff=self.req("login",dict(email="trainer",password=server.DEMO_PASSWORDS["trainer"][0]))["access_token"]
        self.panel=lambda:self.req("panel",token=self.owner)
        self.rahul=next(t for t in self.panel()["trainers"] if t["name"]=="Rahul")
        self.tid=self.rahul["id"]
        self.sid=self.rahul["sessions"][0]["id"]

    def req(self,path,data=None,token=""):
        req=Request(f"http://127.0.0.1:{self.http.server_port}/api/"+path,
            json.dumps(data).encode() if data else None,headers={"Authorization":"Bearer "+token,"Content-Type":"application/json"})
        with urlopen(req,timeout=6) as response:
            return json.load(response)

    def act(self,action,**args):
        return self.req("action",dict(action=action,trainer=self.tid,**args),self.owner)

    def pair(self):
        code=self.act("pair",name="Reception")["code"]
        result=self.req("pair",dict(code=code))["token"]
        with self.assertRaises(HTTPError):
            self.req("pair",dict(code=code))
        return result

    def test_sessions_attendance_two_tvs_and_recovery(self):
        tokens=[self.pair(),self.pair()]
        read=lambda i:self.req("display",token=tokens[i])
        before=read(0)
        self.assertTrue(before["demo"])
        self.assertNotIn("Sample member",json.dumps(before))
        self.assertIn("Tharun",json.dumps(before))
        with ThreadPoolExecutor(2) as pool:
            waits=[pool.submit(self.req,"display?since="+str(before["revision"]),None,t) for t in tokens]
            self.act("check_in")
            for wait in waits:
                t=next(t for t in wait.result()["trainers"] if t["id"]==self.tid)
                self.assertTrue(t["present"])
                self.assertEqual(t["status"],"AVAILABLE")
        self.act("start",session=self.sid)
        with self.assertRaises(HTTPError):
            self.act("start",session=self.sid)
        self.act("pause",session=self.sid)
        self.act("resume",session=self.sid)
        self.assertIn(PUBLIC_LABEL,json.dumps(read(0)))
        self.act("complete",session=self.sid,status="ON_BREAK",expected=stamp(datetime.now(UTC)+timedelta(minutes=10)))
        self.assertEqual(read(0)["trainers"],read(1)["trainers"])
        t=next(t for t in read(1)["trainers"] if t["id"]==self.tid)
        self.assertEqual(t["status"],"ON_BREAK")
        self.assertIsNotNone(t["sessions"][0]["finished"])
        self.act("status",status="AVAILABLE")
        self.act("check_out")
        self.act("absent")
        with server.transaction() as db:
            self.assertIsNotNone(db.one("select ends from trainer_breaks where trainer_id=?",self.tid)["ends"])
        # Reopen the same persisted database with a fresh connection after restart.
        with contextlib.redirect_stdout(io.StringIO()):
            server.init_demo()
        self.assertEqual(next(t for t in read(0)["trainers"] if t["id"]==self.tid)["status"],"ABSENT")

    def test_tenant_roles_consent_and_revocation(self):
        token=self.pair()
        own=self.req("panel",token=self.staff)["trainers"][0]
        other=next(t for t in self.panel()["trainers"] if t["id"]!=own["id"])
        for bearer,body in [(self.staff,dict(action="absent",trainer=other["id"])),(token,dict(action="check_in",trainer=self.tid))]:
            with self.assertRaises(HTTPError) as e:
                self.req("action",body,bearer)
            self.assertEqual(e.exception.code,403)
        with server.transaction(True) as db:
            foreign=uid()
            db.run("insert into gyms(id,name,timezone) values(?,?,?)",foreign,"Other gym","UTC")
            actor=dict(id=uid(),gym_id=foreign,role="owner",user_id=uid())
            with self.assertRaises(PermissionError):
                operate(db,actor,dict(action="absent",trainer=self.tid))
        arjun=next(t for t in self.panel()["trainers"] if t["name"]=="Arjun")
        self.req("action",dict(action="consent",trainer=arjun["id"],client=arjun["clients"][0]["id"],consent=False),self.owner)
        self.assertNotIn("Tharun",json.dumps(self.req("display",token=token)))
        self.act("device_off",device=self.panel()["devices"][0]["id"])
        with self.assertRaises(HTTPError):
            self.req("display",token=token)

    def test_midnight_and_elapsed_estimates(self):
        self.act("check_in")
        self.act("start",session=self.sid)
        with server.transaction() as db:
            dev={"id":uid(),"gym_id":self.panel()["trainers"][0]["sessions"][0]["gym_id"]}
            tomorrow=datetime.now(UTC)+timedelta(days=1)
            t=next(t for t in board(db,dev,True,tomorrow)["trainers"] if t["id"]==self.tid)
            self.assertEqual(t["status"],"IN_SESSION")
            self.assertEqual(t["sessions"][0]["state"],"IN_PROGRESS")
        self.act("complete",session=self.sid,status="AVAILABLE")
        with server.transaction() as db:
            t=next(t for t in board(db,dev,True,tomorrow)["trainers"] if t["id"]==self.tid)
            self.assertEqual(t["sessions"],[])

if __name__=="__main__":
    unittest.main()

