#!/usr/bin/env python3
import json, socket, struct
MAGIC=0x43414D31
with socket.create_connection(('127.0.0.1',9012)) as s:
    while True:
        hdr=s.recv(32)
        if len(hdr)<32: break
        magic,seq,ts,w,h,size=struct.unpack('>IQQIII',hdr)
        data=b''
        while len(data)<size:
            chunk=s.recv(size-len(data))
            if not chunk: raise SystemExit
            data+=chunk
        print(json.dumps({'seq':seq,'w':w,'h':h,'size':len(data)}))
