export const user = JSON.parse(sessionStorage.getItem('interviewhub') || 'null');

export function logout(next) {
  sessionStorage.removeItem('interviewhub');
  location.replace(next === 'admin' ? '/login.html?next=admin' : '/login.html');
}

export function api(path, data) {
  return request(path, data === undefined ? 'GET' : 'POST', data);
}

export function deleteResource(path) {
  return request(path, 'DELETE');
}

async function request(path, method, data) {
  const headers = {};
  if (user) headers.Authorization = 'Bearer ' + user.token;
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch('/api' + path, {
    method, headers, body: JSON.stringify(data)
  });
  if (response.status === 401 && user) logout(location.pathname === '/admin.html' ? 'admin' : null);
  if (response.status === 204) return;
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error(body?.message || 'Request failed (' + response.status + ')');
    error.status = response.status;
    throw error;
  }
  return body;
}
