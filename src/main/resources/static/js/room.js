import { api, user, logout } from './api.js';
import { connect } from './signaling.js';
import { createEditor } from './editor.js';
import { setupSplitters } from './splitters.js';
import { createChat } from './chat.js';
import { setupExecution } from './execution.js';
import { review } from './feedback.js';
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
  status.textContent = room.status === 'ENDED' ? 'Ended' : 'Joining room…';
  document.querySelector('#initial').textContent = user.name.slice(0, 1).toUpperCase();
  document.querySelector('#peerLabel').textContent = user.id === room.interviewerId ? 'Candidate' : 'Interviewer';
  for (const video of document.querySelectorAll('.videos video')) {
    video.addEventListener('playing', () => video.classList.toggle('live', video.videoWidth > 0));
    video.addEventListener('emptied', () => video.classList.remove('live'));
  }
  end.hidden = user.id !== room.interviewerId || room.status === 'ENDED';
  end.onclick = async () => {
    try {
      await api(path + '/end', {});
      location.reload();
    } catch (e) { showError(e); }
  };
  if (room.status === 'ENDED') return review(room, showError);
  document.querySelector('#workspace').hidden = false;
  setupSplitters(document.querySelector('.panes'));
  const remote = document.querySelector('#remote');
  const play = document.querySelector('#play');
  remote.onloadedmetadata = () => remote.play().catch(() => { play.hidden = false; });
  play.onclick = async () => { await remote.play(); play.hidden = true; };
  // The editor and output panel can render while the camera prompt is still open.
  let socket;
  const send = (type, data) => socket?.send(type, data) ?? false;
  const editor = createEditor(send, user.id, showError);
  const chat = createChat(send);
  const display = setupExecution(roomId, editor);
  const config = await api('/config');
  status.textContent = 'Waiting for camera and mic permissions';
  const stream = await localMedia();
  const update = state => {
    status.dataset.state = state;
    status.textContent = state === 'waiting' ? 'Waiting for peer' : 'Media · ' + state;
  };
  const peer = createPeer(config, stream, remote, send, update);
  const receive = async message => {
    if (message.type === 'chat') return chat.receive(message.data);
    if (message.type === 'code' && message.data?.result) return display(message.data.result);
    if (message.type === 'code' || message.type === 'lang') return editor.receive(message);
    if (message.type === 'ready') {
      editor.snapshot();
      chat.enable(true);
    }
    if (message.type === 'offer') chat.enable(true);
    if (message.type === 'peer-left') chat.enable(false);
    await peer.receive(message);
  };
  function stop() {
    chat.enable(false);
    peer.reset();
    stream.getTracks().forEach(track => track.stop());
  }
  function closed(event) {
    stop();
    if (event.code === 4002) return location.replace('/dashboard.html');
    if (event.code === 4000) return location.reload();
    status.dataset.state = 'disconnected';
    status.textContent = event.code === 4001 ? 'Already open in another tab' : 'Disconnected · reload to rejoin';
  }
  update('waiting');
  socket = connect(roomId, user.token, receive, closed, showError);
  window.addEventListener('pagehide', () => { socket.close(); stop(); }, {once:true});
}

if (user) enter().catch(showError);
