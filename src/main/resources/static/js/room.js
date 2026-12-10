import { api, user, logout } from './api.js';
import { connect } from './signaling.js';
import { createPeer, localMedia } from './webrtc.js';

if (!user) logout();
const roomId = new URLSearchParams(location.search).get('id');
const end = document.querySelector('#end');
const status = document.querySelector('#status');
const showError = e => { document.querySelector('[role=alert]').textContent = e.message; };

async function enter() {
  if (!/^\d+$/.test(roomId)) throw new Error('Invalid room ID');
  const path = '/rooms/' + roomId;
  const room = await api(path);
  document.querySelector('#code').textContent = 'Room ' + room.code;
  status.textContent = room.status;
  end.hidden = user.id !== room.interviewerId || room.status === 'ENDED';
  end.onclick = async () => {
    try {
      await api(path + '/end', {});
      location.reload();
    } catch (e) { showError(e); }
  };
  if (room.status === 'ENDED') return;
  document.querySelector('#workspace').hidden = false;
  const remote = document.querySelector('#remote');
  const play = document.querySelector('#play');
  remote.onloadedmetadata = () => remote.play().catch(() => { play.hidden = false; });
  play.onclick = async () => { await remote.play(); play.hidden = true; };
  const config = await api('/config');
  const stream = await localMedia();
  const send = (type, data) => socket.send(type, data);
  const update = state => { status.textContent = state === 'waiting' ? 'Waiting for peer' : 'Media · ' + state; };
  const peer = createPeer(config, stream, remote, send, update);
  const receive = async message => {
    await peer.receive(message);
  };
  function stop() {
    peer.reset();
    stream.getTracks().forEach(track => track.stop());
  }
  function closed(event) {
    stop();
    if (event.code === 4000) return location.reload();
    status.textContent = event.code === 4001 ? 'Already open in another tab' : 'Disconnected · reload to rejoin';
  }
  update('waiting');
  const socket = connect(roomId, user.token, receive, closed, showError);
  window.addEventListener('pagehide', () => { socket.close(); stop(); }, {once:true});
}

if (user) enter().catch(showError);
