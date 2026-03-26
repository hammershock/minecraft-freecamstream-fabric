#!/usr/bin/env python3
import argparse
import socket
import struct
import subprocess
import sys

MAGIC = 0x43414D31
HEADER_FMT = '>IQQIII'
HEADER_SIZE = struct.calcsize(HEADER_FMT)


def recv_exact(sock, n):
    buf = bytearray()
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise EOFError('socket closed')
        buf.extend(chunk)
    return bytes(buf)


def start_ffmpeg(width, height, fps, codec, preset, output):
    cmd = [
        'ffmpeg',
        '-hide_banner', '-loglevel', 'warning',
        '-f', 'rawvideo',
        '-pixel_format', 'bgra',
        '-video_size', f'{width}x{height}',
        '-framerate', str(fps),
        '-i', '-',
        '-an',
        '-c:v', codec,
        '-preset', preset,
        '-tune', 'zerolatency',
        '-pix_fmt', 'yuv420p',
        '-f', 'mpegts',
        output,
    ]
    print('Spawning:', ' '.join(cmd), file=sys.stderr)
    return subprocess.Popen(cmd, stdin=subprocess.PIPE)


def stop_ffmpeg(proc):
    if proc is None:
        return
    try:
        if proc.stdin:
            proc.stdin.close()
    except Exception:
        pass
    try:
        proc.terminate()
    except Exception:
        pass
    try:
        proc.wait(timeout=2)
    except Exception:
        try:
            proc.kill()
        except Exception:
            pass


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--host', default='127.0.0.1')
    ap.add_argument('--port', type=int, default=9012)
    ap.add_argument('--fps', type=int, default=20)
    ap.add_argument('--output', default='udp://127.0.0.1:10010?pkt_size=1316')
    ap.add_argument('--codec', default='libx264')
    ap.add_argument('--preset', default='ultrafast')
    args = ap.parse_args()

    proc = None
    width = None
    height = None

    try:
        with socket.create_connection((args.host, args.port)) as sock:
            while True:
                header = recv_exact(sock, HEADER_SIZE)
                magic, seq, ts, w, h, size = struct.unpack(HEADER_FMT, header)
                if magic != MAGIC:
                    raise RuntimeError(f'bad magic: {magic:#x}')
                payload = recv_exact(sock, size)

                if proc is None or w != width or h != height:
                    if proc is not None:
                        print(f'[bridge] frame size changed: {width}x{height} -> {w}x{h}, restarting ffmpeg', file=sys.stderr)
                        stop_ffmpeg(proc)
                    width, height = w, h
                    proc = start_ffmpeg(width, height, args.fps, args.codec, args.preset, args.output)

                try:
                    assert proc.stdin is not None
                    proc.stdin.write(payload)
                    proc.stdin.flush()
                except BrokenPipeError:
                    stop_ffmpeg(proc)
                    proc = start_ffmpeg(width, height, args.fps, args.codec, args.preset, args.output)
                    assert proc.stdin is not None
                    proc.stdin.write(payload)
                    proc.stdin.flush()
    finally:
        stop_ffmpeg(proc)


if __name__ == '__main__':
    try:
        main()
    except KeyboardInterrupt:
        pass
