export function createPeer(config, stream, remote, send, update) {
  let pc;
  let pending = [];

  function reset() {
    if (pc) pc.close();
    pc = null;
    pending = [];
    remote.srcObject = null;
  }

  function start() {
    // A returning participant needs fresh ICE credentials and a new negotiation.
    const peer = pc = new RTCPeerConnection(config);
    for (const kind of ['audio', 'video']) {
      const track = stream.getTracks().find(t => t.kind === kind);
      if (track) peer.addTrack(track, stream);
      else peer.addTransceiver(kind, {direction:'recvonly'});
    }
    peer.onicecandidate = ({candidate}) => {
      if (candidate && pc === peer) send('ice', candidate);
    };
    peer.ontrack = event => {
      if (pc === peer && event.streams[0]) remote.srcObject = event.streams[0];
    };
    peer.onconnectionstatechange = () => {
      if (pc === peer) update(peer.connectionState);
    };
    return peer;
  }

  async function receive({type, data}) {
    if (type === 'peer-left') {
      reset();
      update('waiting');
    } else if (type === 'ready') {
      // Only the first socket receives ready, so both sides never initiate together.
      reset();
      const peer = start();
      await peer.setLocalDescription(await peer.createOffer());
      send('offer', peer.localDescription);
    } else if (type === 'ice') {
      // ICE may arrive while the remote SDP is still in flight. addIceCandidate needs it.
      if (pc?.remoteDescription) await pc.addIceCandidate(data);
      else pending.push(data);
    } else if (type === 'offer' || type === 'answer') {
      const peer = pc || start();
      await peer.setRemoteDescription(data);
      for (const candidate of pending.splice(0)) await peer.addIceCandidate(candidate);
      if (type === 'offer') {
        await peer.setLocalDescription(await peer.createAnswer());
        send('answer', peer.localDescription);
      }
    }
  }

  return {receive, reset};
}

export async function localMedia() {
  const notice = document.querySelector('#mediaStatus');
  let stream = new MediaStream();
  try {
    stream = await navigator.mediaDevices.getUserMedia({audio:true, video:true});
  } catch {
    notice.textContent = 'Camera or mic unavailable. Check permissions and HTTPS, then reload. You can still collaborate.';
  }
  document.querySelector('#local').srcObject = stream;
  for (const [id, track, on, off] of [
    ['mic', stream.getAudioTracks()[0], 'Mute', 'Unmute'],
    ['camera', stream.getVideoTracks()[0], 'Camera off', 'Camera on']
  ]) {
    if (!track) continue;
    const button = document.getElementById(id);
    button.disabled = false;
    button.onclick = () => {
      track.enabled = !track.enabled;
      button.textContent = track.enabled ? on : off;
      button.setAttribute('aria-pressed', String(!track.enabled));
    };
  }
  return stream;
}
