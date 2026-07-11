import React, { useState, useEffect, useRef } from 'react';
import axios from 'axios';
import api from './api';
import { isLoggedIn, getRole, setSession, logout, getToken } from './auth';
import './App.css';

// Mock city/coord lookup (frontend display only; backend resolves name server-side too)
const MOCK_CITY_LOOKUP = {
  bangalore: 'Bangalore, Karnataka, India',
  hyderabad: 'Hyderabad, Telangana, India',
  'new york': 'New York, NY, USA',
  delhi: 'Delhi, India'
};
const MOCK_COORD_LOOKUP = [
  { lat: 12.9716, lng: 77.5946, name: 'Bangalore, Karnataka, India' },
  { lat: 17.385, lng: 78.4867, name: 'Hyderabad, Telangana, India' },
  { lat: 28.6139, lng: 77.209, name: 'Delhi, India' },
  { lat: 40.7128, lng: -74.006, name: 'New York, NY, USA' }
];

function App() {
  const [messages, setMessages] = useState([
    { sender: 'bot', text: 'Hi! What service do you need? (e.g., plumber, electrician)' }
  ]);
  const [input, setInput] = useState('');
  const [step, setStep] = useState('askService');
  const [serviceType, setServiceType] = useState('');
  const [location, setLocation] = useState(null);
  const [resolvedLocationName, setResolvedLocationName] = useState('');
  const [mockGoogleMaps, setMockGoogleMaps] = useState(false);
  const [minimized, setMinimized] = useState(false);
  const [availableServices, setAvailableServices] = useState([]);
  const [serviceSuggestionsPage, setServiceSuggestionsPage] = useState(0);
  const [serviceSuggestionsTotal, setServiceSuggestionsTotal] = useState(0);
  const [serviceSuggestionsSize] = useState(10);
  const [showServiceSuggestions, setShowServiceSuggestions] = useState(false);
  const [serviceSearch, setServiceSearch] = useState('');
  const [selectedService, setSelectedService] = useState('');
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);
  const [loadingServices, setLoadingServices] = useState(false);

  // auth
  const [loggedIn, setLoggedIn] = useState(isLoggedIn());
  const [role, setRole] = useState(getRole());
  const [showAuth, setShowAuth] = useState(false);
  const [authMode, setAuthMode] = useState('login'); // login | register
  const [authForm, setAuthForm] = useState({ email: '', password: '', role: 'CUSTOMER' });

  // bookings / ratings
  const [foundPros, setFoundPros] = useState([]);
  const [myBookings, setMyBookings] = useState([]);
  const [incoming, setIncoming] = useState([]);
  const [view, setView] = useState('chat'); // chat | bookings | admin
  const [ratingForm, setRatingForm] = useState({ proId: null, stars: 5, comment: '' });
  const [toast, setToast] = useState(null); // { type: 'success'|'error', msg }

  const showToast = (type, msg) => {
    setToast({ type, msg });
    setTimeout(() => setToast(null), 3500);
  };

  useEffect(() => {
    fetch('/config.json')
      .then((res) => res.json())
      .then((cfg) => setMockGoogleMaps(!!cfg.mockGoogleMaps))
      .catch(() => setMockGoogleMaps(false));
  }, []);

  const resetChat = () => {
    setMessages([{ sender: 'bot', text: 'Hi! What service do you need? (e.g., plumber, electrician)' }]);
    setInput('');
    setStep('askService');
    setServiceType('');
    setLocation(null);
    setFoundPros([]);
  };

  // ---------- AUTH ----------
  const handleAuth = async () => {
    try {
      const url = authMode === 'login' ? '/api/auth/login' : '/api/auth/register';
      const res = await api.post(url, authForm);
      setSession(res.data.token, res.data.role, res.data.userId, res.data.email);
      setLoggedIn(true);
      setRole(res.data.role);
      setShowAuth(false);
      setAuthForm({ email: '', password: '', role: 'CUSTOMER' });
      loadBookings();
    } catch (err) {
      showToast('error', 'Sign-in failed: ' + (err.response?.data?.error || 'check your credentials'));
    }
  };

  const handleLogout = () => {
    logout();
    setLoggedIn(false);
    setRole(null);
    setMyBookings([]);
    setIncoming([]);
    setView('chat');
    resetChat();
  };

  const loadBookings = async () => {
    try {
      if (role === 'CUSTOMER') {
        const r = await api.get('/api/bookings/me');
        setMyBookings(r.data);
      } else if (role === 'PROFESSIONAL') {
        const r = await api.get('/api/bookings/professional/me');
        setIncoming(r.data);
      }
    } catch (e) {
      /* ignore */
    }
  };

  useEffect(() => {
    if (loggedIn) loadBookings();
    // eslint-disable-next-line
  }, [loggedIn, view]);

  // ---------- CHATBOT ----------
  const handleSend = async () => {
    if (!input.trim()) return;
    setMessages((prev) => [...prev, { sender: 'user', text: input }]);

    if (step === 'askService') {
      try {
        const res = await api.post(`/api/extractServiceType?page=0&size=${serviceSuggestionsSize}`, { query: input.trim() });
        const extractedServiceType = res.data.serviceType;
        if (res.data.message && res.data.availableServices) {
          setMessages((prev) => [...prev, { sender: 'bot', text: res.data.message }]);
          setAvailableServices(res.data.availableServices);
          setServiceSuggestionsTotal(res.data.totalServices || 0);
          setShowServiceSuggestions(true);
          setInput('');
          setSelectedService('');
          setServiceSearch('');
          setServiceSuggestionsPage(0);
          setDropdownOpen(false);
          return;
        }
        if (!extractedServiceType) {
          setMessages((prev) => [...prev, { sender: 'bot', text: 'Sorry, I could not identify the service type. Please try again.' }]);
          setInput('');
          return;
        }
        setServiceType(extractedServiceType);
        setMessages((prev) => [...prev, { sender: 'bot', text: 'Please share your location or type your city.' }]);
        setStep('askLocation');
        setShowServiceSuggestions(false);
      } catch (err) {
        setMessages((prev) => [...prev, { sender: 'bot', text: 'Error identifying professional.' }]);
      }
    } else if (step === 'askLocation') {
      const locationName = await fetchLocationName(null, null, input.trim());
      setResolvedLocationName(locationName);
      await fetchProfessionals(serviceType, null, null, input.trim(), locationName);
      setStep('done');
    }
    setInput('');
  };

  const fetchServices = async (search, page, append = false) => {
    setLoadingServices(true);
    try {
      const res = await api.post(`/api/extractServiceType?page=${page}&size=${serviceSuggestionsSize}`, { query: search });
      if (res.data.availableServices) {
        setAvailableServices((prev) => (append ? [...prev, ...res.data.availableServices] : res.data.availableServices));
        setServiceSuggestionsTotal(res.data.totalServices || 0);
        setServiceSuggestionsPage(page);
      }
    } finally {
      setLoadingServices(false);
    }
  };

  const handleDropdownOpen = () => {
    setDropdownOpen(true);
    if (availableServices.length === 0) fetchServices(serviceSearch, 0, false);
  };
  const handleDropdownClose = () => setDropdownOpen(false);
  const handleServiceSearchChange = (e) => {
    const value = e.target.value;
    setServiceSearch(value);
    setAvailableServices([]);
    setServiceSuggestionsPage(0);
    fetchServices(value, 0, false);
  };
  const handleDropdownScroll = (e) => {
    const { scrollTop, scrollHeight, clientHeight } = e.target;
    if (!loadingServices && scrollTop + clientHeight >= scrollHeight - 10 && availableServices.length < serviceSuggestionsTotal) {
      fetchServices(serviceSearch, serviceSuggestionsPage + 1, true);
    }
  };
  const handleServiceSuggestionSelect = (service) => {
    setInput(service);
    setShowServiceSuggestions(false);
    setDropdownOpen(false);
    setTimeout(() => handleSend(), 0);
  };

  const handleUseCurrentLocation = async () => {
    if (navigator.geolocation) {
      setMessages((prev) => [...prev, { sender: 'user', text: 'Use my current location' }]);
      navigator.geolocation.getCurrentPosition(
        async (pos) => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          setLocation({ lat, lng });
          const locationName = await fetchLocationName(lat, lng);
          setResolvedLocationName(locationName);
          await fetchProfessionals(serviceType, lat, lng, null, locationName);
          setStep('done');
        },
        async () => {
          setMessages((prev) => [...prev, { sender: 'bot', text: 'Could not get your location. Please type your city manually.' }]);
        }
      );
    } else {
      setMessages((prev) => [...prev, { sender: 'bot', text: 'Geolocation not supported. Please type your city manually.' }]);
    }
  };

  const fetchLocationName = async (lat, lng, city) => {
    if (mockGoogleMaps) {
      if (city) {
        const key = city.trim().toLowerCase();
        if (MOCK_CITY_LOOKUP[key]) return MOCK_CITY_LOOKUP[key];
        return `Mocked City: ${city}`;
      }
      if (lat && lng) {
        const found = MOCK_COORD_LOOKUP.find((loc) => Math.abs(loc.lat - lat) < 0.1 && Math.abs(loc.lng - lng) < 0.1);
        if (found) return found.name;
        return `Mocked Location (${lat}, ${lng})`;
      }
      return 'Mocked Location';
    }
    try {
      let url = 'https://maps.googleapis.com/maps/api/geocode/json?';
      if (lat && lng) url += `latlng=${lat},${lng}`;
      else if (city) url += `address=${encodeURIComponent(city)}`;
      else return '';
      url += `&key=YOUR_GOOGLE_MAPS_API_KEY`;
      const res = await axios.get(url);
      if (res.data && res.data.results && res.data.results.length > 0) return res.data.results[0].formatted_address;
      return '';
    } catch {
      return '';
    }
  };

  const fetchProfessionals = async (service, lat, lng, city, locationName) => {
    try {
      let url = `/api/findProfessionals?serviceType=${encodeURIComponent(service)}`;
      if (lat && lng) url += `&lat=${lat}&lng=${lng}`;
      else if (city) url += `&city=${encodeURIComponent(city)}`;
      const res = await api.get(url);
      const list = res.data.filter((x) => x.name); // strip the meta entry
      setFoundPros(list);
      if (list.length > 0) {
        setMessages((prev) => [
          ...prev,
          { sender: 'bot', text: `I found ${list.length} ${service}${list.length > 1 ? 's' : ''}${locationName ? ' near ' + locationName : ''}. See the cards below and tap Book on the one you like. 👇` }
        ]);
      } else {
        setMessages((prev) => [...prev, { sender: 'bot', text: `Sorry, I couldn't find any ${service}s${locationName ? ' near ' + locationName : ''} right now. Try another city or service.` }]);
      }
    } catch (err) {
      setMessages((prev) => [...prev, { sender: 'bot', text: 'Error contacting server.' }]);
    }
  };

  const handleBook = async (pro) => {
    if (!loggedIn) {
      setShowAuth(true);
      return;
    }
    try {
      await api.post('/api/bookings', {
        professionalId: pro.id,
        serviceType,
        lat: location?.lat,
        lng: location?.lng,
        locationName: resolvedLocationName
      });
      showToast('success', `Booking request sent to ${pro.name}.`);
      loadBookings();
    } catch (e) {
      showToast('error', 'Booking failed: ' + (e.response?.data?.error || 'please try again'));
    }
  };

  const handleStatus = async (id, status) => {
    try {
      await api.patch(`/api/bookings/${id}/status`, { status });
      loadBookings();
    } catch (e) {
      showToast('error', 'Update failed: ' + (e.response?.data?.error || 'please try again'));
    }
  };

  const handleRate = async () => {
    try {
      await api.post('/api/ratings', {
        professionalId: ratingForm.proId,
        stars: Number(ratingForm.stars),
        comment: ratingForm.comment
      });
      showToast('success', 'Thanks for your rating!');
      setRatingForm({ proId: null, stars: 5, comment: '' });
      loadBookings();
    } catch (e) {
      showToast('error', 'Rating failed: ' + (e.response?.data?.error || 'please try again'));
    }
  };

  // ---------- RENDER ----------
  return (
    <div className="page">
      {toast && <div className={`toast toast-${toast.type}`}>{toast.msg}</div>}
      <header className="topbar">
        <span className="brand">Smart Services</span>
        <nav>
          <button className={view === 'chat' ? 'nav active' : 'nav'} onClick={() => setView('chat')}>Chat</button>
          {loggedIn && role === 'CUSTOMER' && (
            <button className={view === 'bookings' ? 'nav active' : 'nav'} onClick={() => setView('bookings')}>My Bookings</button>
          )}
          {loggedIn && role === 'PROFESSIONAL' && (
            <button className={view === 'bookings' ? 'nav active' : 'nav'} onClick={() => setView('bookings')}>Incoming</button>
          )}
          {loggedIn && role === 'ADMIN' && (
            <button className={view === 'admin' ? 'nav active' : 'nav'} onClick={() => setView('admin')}>Admin</button>
          )}
          {!loggedIn ? (
            <button className="nav" onClick={() => { setAuthMode('login'); setShowAuth(true); }}>Login</button>
          ) : (
            <button className="nav" onClick={handleLogout}>Logout ({role})</button>
          )}
        </nav>
      </header>

      {showAuth && (
        <div className="modal-backdrop">
          <div className="modal">
            <h3>{authMode === 'login' ? 'Login' : 'Register'}</h3>
            <input placeholder="email" value={authForm.email} onChange={(e) => setAuthForm({ ...authForm, email: e.target.value })} />
            <input placeholder="password" type="password" value={authForm.password} onChange={(e) => setAuthForm({ ...authForm, password: e.target.value })} />
            {authMode === 'register' && (
              <select value={authForm.role} onChange={(e) => setAuthForm({ ...authForm, role: e.target.value })}>
                <option value="CUSTOMER">Customer</option>
                <option value="PROFESSIONAL">Professional</option>
                <option value="ADMIN">Admin</option>
              </select>
            )}
            <button onClick={handleAuth}>{authMode === 'login' ? 'Login' : 'Register'}</button>
            <button className="link" onClick={() => setAuthMode(authMode === 'login' ? 'register' : 'login')}>
              {authMode === 'login' ? 'Need an account? Register' : 'Have an account? Login'}
            </button>
            <button className="link" onClick={() => setShowAuth(false)}>Cancel</button>
          </div>
        </div>
      )}

      <main className="content">
        {view === 'chat' && (
          <>
            <div className="chat-container">
              <div className="chat-box-header">
                <span>💬 Find a Professional</span>
                <button className="minimize-btn" onClick={() => setMinimized((m) => !m)}>{minimized ? '▢' : '—'}</button>
              </div>
              {!minimized && (
                <>
                  <div className="chat-box">
                    {messages.map((msg, idx) => (
                      <div key={idx} className={msg.sender}>
                        {msg.text.split('\n').map((line, i) => <div key={i}>{line}</div>)}
                      </div>
                    ))}
                    {showServiceSuggestions && (
                      <div className="service-suggestions-dropdown">
                        <div>Available services:</div>
                        <div style={{ position: 'relative', margin: '8px 0' }}>
                          <button className="service-suggestions-dropdown-btn" onClick={dropdownOpen ? handleDropdownClose : handleDropdownOpen}>
                            {selectedService || 'Select a service'}
                          </button>
                          {dropdownOpen && (
                            <div className="service-suggestions-dropdown-list" ref={dropdownRef} onScroll={handleDropdownScroll} style={{ position: 'absolute', top: '100%', left: 0, right: 0, maxHeight: '180px', overflowY: 'auto', background: '#fff', border: '1px solid #c3d0e8', borderRadius: '6px', zIndex: 10, marginTop: '2px' }}>
                              <input type="text" className="service-suggestions-search" placeholder="Search services..." value={serviceSearch} onChange={handleServiceSearchChange} style={{ width: '96%', margin: '6px 2%', marginBottom: 6 }} autoFocus />
                              {availableServices.length === 0 && !loadingServices && <div style={{ padding: 8, color: '#888' }}>No services found</div>}
                              {availableServices.map((service, idx) => (
                                <div key={idx} className="service-suggestions-dropdown-item" onClick={() => handleServiceSuggestionSelect(service)}>{service}</div>
                              ))}
                              {loadingServices && <div style={{ padding: 8, color: '#888' }}>Loading...</div>}
                            </div>
                          )}
                        </div>
                      </div>
                    )}
                  </div>
                  <div className="input-box">
                    {step === 'askLocation' && (
                      <div className="location-options">
                        <button className="location-btn" onClick={handleUseCurrentLocation} disabled={step === 'done'}>📍 Use my current location</button>
                        <div className="location-divider">or</div>
                      </div>
                    )}
                    <div className="input-row">
                      <input type="text" value={input} onChange={(e) => setInput(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey && input.trim() && step !== 'done') { e.preventDefault(); handleSend(); } }} placeholder={step === 'askService' ? 'Type a service (e.g., plumber)...' : step === 'askLocation' ? 'Type your city name...' : ''} disabled={step === 'done'} />
                      <button onClick={handleSend} disabled={step === 'done'}>Send</button>
                    </div>
                  </div>
                </>
              )}
            </div>

            {foundPros.length > 0 && (
              <div className="pro-cards">
                <h3>Professionals found</h3>
                {foundPros.map((pro) => (
                  <div key={pro.id} className="pro-card">
                    <div><strong>{pro.name}</strong> — {pro.serviceType}</div>
                    <div>📍 {pro.address}</div>
                    <div>📞 {pro.phone && pro.phone !== 'N/A' ? pro.phone : 'N/A'}</div>
                    <div>★ {pro.ratingAverage?.toFixed(1) || '0.0'} ({pro.ratingCount || 0})</div>
                    <button onClick={() => handleBook(pro)} disabled={!pro.available}>{pro.available ? 'Book' : 'Unavailable'}</button>
                  </div>
                ))}
              </div>
            )}
          </>
        )}

        {view === 'bookings' && (
          <div className="panel">
            <h3>{role === 'CUSTOMER' ? 'My Bookings' : 'Incoming Requests'}</h3>
            {role === 'CUSTOMER' && myBookings.length === 0 && (
              <div className="empty-state">You have no bookings yet. Head to Chat to find a professional.</div>
            )}
            {role === 'PROFESSIONAL' && incoming.length === 0 && (
              <div className="empty-state">No incoming requests right now.</div>
            )}
            {role === 'CUSTOMER' && myBookings.map((b) => (
              <div key={b.id} className="booking-card">
                <div className="booking-top">
                  <strong>{b.professionalName || `Pro #${b.professionalId}`}</strong>
                  <span className={`status-badge status-${(b.status || '').toLowerCase()}`}>{b.status}</span>
                </div>
                <div className="booking-meta">{b.serviceType}{b.locationName ? ` · ${b.locationName}` : ''}</div>
                {b.professionalPhone && b.professionalPhone !== 'N/A' && <div className="booking-meta">📞 {b.professionalPhone}</div>}
                {b.status === 'COMPLETED' && (
                  <button onClick={() => setRatingForm({ ...ratingForm, proId: b.professionalId })}>Rate this pro</button>
                )}
              </div>
            ))}
            {role === 'PROFESSIONAL' && incoming.map((b) => (
              <div key={b.id} className="booking-card">
                <div className="booking-top">
                  <strong>{b.customerEmail || `Customer #${b.customerId}`}</strong>
                  <span className={`status-badge status-${(b.status || '').toLowerCase()}`}>{b.status}</span>
                </div>
                <div className="booking-meta">{b.serviceType}{b.locationName ? ` · ${b.locationName}` : ''}</div>
                {b.status === 'REQUESTED' && (
                  <div className="booking-actions">
                    <button onClick={() => handleStatus(b.id, 'ACCEPTED')}>Accept</button>
                    <button className="btn-danger" onClick={() => handleStatus(b.id, 'CANCELLED')}>Decline</button>
                  </div>
                )}
                {b.status === 'ACCEPTED' && (
                  <button onClick={() => handleStatus(b.id, 'COMPLETED')}>Mark Completed</button>
                )}
              </div>
            ))}
          </div>
        )}

        {view === 'admin' && <AdminPanel api={api} />}

        {ratingForm.proId && (
          <div className="modal-backdrop">
            <div className="modal">
              <h3>Rate Professional #{ratingForm.proId}</h3>
              <select value={ratingForm.stars} onChange={(e) => setRatingForm({ ...ratingForm, stars: e.target.value })}>
                {[1, 2, 3, 4, 5].map((s) => <option key={s} value={s}>{s} ★</option>)}
              </select>
              <textarea placeholder="comment" value={ratingForm.comment} onChange={(e) => setRatingForm({ ...ratingForm, comment: e.target.value })} />
              <button onClick={handleRate}>Submit Rating</button>
              <button className="link" onClick={() => setRatingForm({ proId: null, stars: 5, comment: '' })}>Cancel</button>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

function AdminPanel({ api }) {
  const [pros, setPros] = useState([]);
  const [form, setForm] = useState({ name: '', serviceType: '', location: '', phone: '', lat: '', lng: '' });
  const [err, setErr] = useState('');

  const load = () => api.get('/api/admin/professionals').then((r) => setPros(r.data)).catch((e) => setErr(e.response?.data?.error || 'load failed'));
  useEffect(() => { load(); }, []);

  const create = async () => {
    try {
      await api.post('/api/admin/professionals', {
        ...form,
        lat: parseFloat(form.lat) || 0,
        lng: parseFloat(form.lng) || 0,
        available: true
      });
      setForm({ name: '', serviceType: '', location: '', phone: '', lat: '', lng: '' });
      load();
    } catch (e) { setErr(e.response?.data?.error || 'create failed'); }
  };

  const toggle = async (p) => {
    await api.patch(`/api/admin/professionals/${p.id}`, { available: !p.available });
    load();
  };
  const del = async (id) => { await api.delete(`/api/admin/professionals/${id}`); load(); };

  return (
    <div className="panel">
      <h3>Admin — Professionals</h3>
      {err && <div className="err">{err}</div>}
      <div className="admin-form">
        <input placeholder="name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <input placeholder="serviceType" value={form.serviceType} onChange={(e) => setForm({ ...form, serviceType: e.target.value })} />
        <input placeholder="location" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
        <input placeholder="phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
        <input placeholder="lat" value={form.lat} onChange={(e) => setForm({ ...form, lat: e.target.value })} />
        <input placeholder="lng" value={form.lng} onChange={(e) => setForm({ ...form, lng: e.target.value })} />
        <button onClick={create}>Add Professional</button>
      </div>
      <table className="admin-table">
        <thead><tr><th>Name</th><th>Service</th><th>Location</th><th>Phone</th><th>Avail</th><th></th></tr></thead>
        <tbody>
          {pros.map((p) => (
            <tr key={p.id}>
              <td>{p.name}</td><td>{p.serviceType}</td><td>{p.location}</td><td>{p.phone}</td>
              <td>{p.available ? 'yes' : 'no'}</td>
              <td><button onClick={() => toggle(p)}>toggle</button><button onClick={() => del(p.id)}>delete</button></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default App;
