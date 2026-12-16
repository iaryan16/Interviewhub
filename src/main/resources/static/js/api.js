export const user = JSON.parse(sessionStorage.getItem('interviewhub') || 'null');

export function logout(next) {
  sessionStorage.removeItem('interviewhub');
  location.replace(next === 'admin' ? '/login.html?next=admin' : '/login.html');
}

export async function api(path, data) {
  const headers = {};
  if (user) headers.Authorization = 'Bearer ' + user.token;
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch('/api' + path, {
    method: data === undefined ? 'GET' : 'POST', headers, body: JSON.stringify(data)
  });
  if (response.status === 401 && user) logout(location.pathname === '/admin.html' ? 'admin' : null);
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error(body?.message || 'Request failed (' + response.status + ')');
    error.status = response.status;
    throw error;
  }
  return body;
}
