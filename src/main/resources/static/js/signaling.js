export function connect(roomId, token, receive, closed, fail) {
  const url = new URL('/ws/room', location.href);
  url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
  url.search = new URLSearchParams({roomId, token});
  const socket = new WebSocket(url);
  let queue = Promise.resolve();
  socket.onmessage = event => {
    // Preserve order even when processing an offer requires several asynchronous browser calls.
    queue = queue.then(() => receive(JSON.parse(event.data))).catch(fail);
  };
  socket.onclose = closed;
  return {
    send(type, data) {
      if (socket.readyState !== WebSocket.OPEN) return false;
      socket.send(JSON.stringify({type, data}));
      return true;
    },
    close() { socket.close(); }
  };
}
