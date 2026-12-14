"""Wake paired displays on committed changes from any gateway instance."""
import json
import os
import threading
import time
from urllib.parse import urlencode
import websocket

def listen(condition):
    delay=1
    while True:
        socket=None
        try:
            base=os.environ["SUPABASE_URL"].replace("https://","wss://").rstrip("/")
            # Supply the service_role JWT only on this trusted server.
            jwt=os.environ["SUPABASE_REALTIME_JWT"]
            key=os.environ["SUPABASE_PUBLISHABLE_KEY"]
            socket=websocket.create_connection(base+"/realtime/v1/websocket?"+urlencode({"apikey":key,"vsn":"1.0.0"}),timeout=10)
            topic="realtime:trainer-updates"
            def send(topic,event,payload,ref):
                socket.send(json.dumps(dict(topic=topic,event=event,payload=payload,ref=str(ref))))
            send(topic,"phx_join",dict(config=dict(postgres_changes=[dict(event="*",schema="public",table="trainer_revisions")]),access_token=jwt),1)
            last=time.monotonic()
            ref=2
            while True:
                if time.monotonic()-last>=15:
                    send("phoenix","heartbeat",{},ref)
                    ref+=1
                    last=time.monotonic()
                try:
                    message=json.loads(socket.recv())
                except websocket.WebSocketTimeoutException:
                    continue
                if message["event"] in ("phx_error","phx_close") or message.get("payload",{}).get("status")=="error":
                    raise ConnectionError()
                if message["event"] in ("postgres_changes","phx_reply"):
                    delay=1
                    with condition:
                        condition.notify_all()
        except Exception:
            time.sleep(delay)
            delay=min(delay*2,30)
        finally:
            if socket: socket.close()

