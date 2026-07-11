// Tiny auth helper backed by localStorage. Tokens are kept client-side only.
export function getToken() {
  return localStorage.getItem('token');
}

export function setSession(token, role, userId, email) {
  localStorage.setItem('token', token);
  localStorage.setItem('role', role);
  localStorage.setItem('userId', String(userId));
  localStorage.setItem('email', email);
}

export function clearSession() {
  ['token', 'role', 'userId', 'email'].forEach((k) => localStorage.removeItem(k));
}

export function getRole() {
  return localStorage.getItem('role');
}

export function isLoggedIn() {
  return !!getToken();
}

export function logout() {
  clearSession();
}
