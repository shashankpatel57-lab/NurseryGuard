#!/usr/bin/env python3
"""Opaque TCP relay. Endpoints authenticate and encrypt payloads themselves.
Deploy privately; this preview has no account system or production abuse controls.
"""
import asyncio, re, os
ROOMS = {}
MAX_WAITING = 100
LOCK = asyncio.Lock()
async def copy(reader, writer):
    while True:
        data = await reader.read(65536)
        if not data: return
        writer.write(data)
        await writer.drain()
async def client(r,w):
    entry=None; key=None; owner=False; done=None
    try:
        m=re.fullmatch(rb'([0-9a-f]{32}) ([BP])\n',await asyncio.wait_for(r.readline(),5))
        if not m: return
        room,role=m.groups(); key=(room,role); other=(room,b'P' if role==b'B' else b'B')
        loop=asyncio.get_running_loop()
        async with LOCK:
            peer=ROOMS.pop(other,None)
            if peer is None:
                if key in ROOMS or len(ROOMS)>=MAX_WAITING: return
                matched,done=loop.create_future(),loop.create_future();entry=(r,w,matched,done);ROOMS[key]=entry
            else:
                pr,pw,matched,done=peer;owner=True;matched.set_result(True)
        if not owner:
            try: await asyncio.wait_for(asyncio.shield(matched),8)
            except asyncio.TimeoutError:
                async with LOCK:
                    if ROOMS.get(key) is entry: ROOMS.pop(key,None);return
                if not matched.done():return
            await asyncio.shield(done);return
        w.write(b'\x01');pw.write(b'\x01');await w.drain();await pw.drain()
        tasks=[asyncio.create_task(copy(r,pw)),asyncio.create_task(copy(pr,w))]
        try: await asyncio.wait(tasks,return_when=asyncio.FIRST_COMPLETED)
        finally:
            for t in tasks:t.cancel()
            await asyncio.gather(*tasks,return_exceptions=True)
    except (OSError, asyncio.TimeoutError, asyncio.IncompleteReadError, ValueError): pass
    finally:
        if entry is not None:
            async with LOCK:
                if ROOMS.get(key) is entry: ROOMS.pop(key,None)
        if owner and done is not None and not done.done():done.set_result(True)
        w.close()
        try: await w.wait_closed()
        except OSError: pass
async def main():
    server=await asyncio.start_server(client,os.getenv('BIND','0.0.0.0'),int(os.getenv('PORT','45882')),limit=256)
    async with server: await server.serve_forever()
if __name__=='__main__':asyncio.run(main())