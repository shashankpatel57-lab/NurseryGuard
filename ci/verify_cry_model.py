"""Run the exact packaged TFLite model on two public-domain infant cry recordings.
A high-scoring authentic window is exported as a device startup reference fixture.
No recording from a user or microphone is collected.
"""
from pathlib import Path
import subprocess, sys, numpy as np
from tflite_runtime.interpreter import Interpreter
import imageio_ffmpeg

asset = Path('app/src/main/assets')
m = Interpreter(model_path=str(asset/'yamnet.tflite'), num_threads=2)
m.allocate_tensors()
i,o=m.get_input_details()[0],m.get_output_details()[0]
assert tuple(i['shape']) in ((15600,), (1,15600)), i
assert tuple(o['shape']) == (1,521), o
assert i['dtype']==o['dtype']==np.float32
def infer(pcm):
    m.set_tensor(i['index'], pcm.astype(np.float32).reshape(i['shape']))
    m.invoke()
    p=m.get_tensor(o['index']).reshape(-1)
    assert np.all(np.isfinite(p))
    return p
def score(p):
    s=max(p[20], .82*p[19], .70*p[21], .66*p[22])
    play=max(p[14],p[4],p[15])
    if play>.30 and play>s*3 and p[20]<.12: s*=.65
    return float(s)
def process(pcm):
    p=pcm.astype(np.float32)/32768
    p-=p.mean()
    return p
def boost_score(p):
    a=score(infer(p)); rms=np.sqrt(np.mean(p*p))
    gain=min(5., .035/rms) if .0012<=rms<.035 else 1.
    if gain>1.15 and a<.30: a=max(a,score(infer(np.clip(p*gain,-1,1))))
    return a if rms>=.0012 else 0.
silence=score(infer(np.zeros(15600,dtype=np.float32)))
print('SILENCE_SCORE',silence)
assert silence<=.10
best=(-1,None)
for f in sys.argv[1:]:
    wav=subprocess.check_output([imageio_ffmpeg.get_ffmpeg_exe(),'-loglevel','error','-i',f,'-ac','1','-ar','16000','-f','s16le','-'])
    samples=np.frombuffer(wav,dtype='<i2')
    raw=[];quiet=[]
    for start in range(0,len(samples)-15600+1,6400):
        b=samples[start:start+15600]; p=process(b)
        sc=score(infer(p));raw.append(sc);quiet.append(boost_score(p*.12))
        if sc>best[0]: best=(sc,b.copy())
    assert raw,'No complete audio window'
    print(f,'REAL_CRY_PEAK',round(max(raw),4),'ATTENUATED_CRY_PEAK',round(max(quiet),4),'WINDOWS',len(raw))
    assert max(raw)>=.18, 'Real cry reference did not score above 0.18'
    assert max(quiet)>=.075, 'Quiet cry reference did not meet high sensitivity threshold'
assert best[0]>=.18 and best[1] is not None
(asset/'cry_selftest.pcm').write_bytes(best[1].astype('<i2').tobytes())
print('REFERENCE_PCM_BYTES', (asset/'cry_selftest.pcm').stat().st_size, 'REFERENCE_CRY_SCORE',best[0])
