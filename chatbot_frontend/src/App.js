import React, { useState, useEffect } from 'react';
import axios from 'axios';
import './App.css';

// Example service types you can map (should match backend config):
// plumber, electrician, carpenter, painter, ac technician, gardener, pest control, appliance repair, etc.

// Advanced mock data for cities and coordinates
const MOCK_CITY_LOOKUP = {
  "bangalore": "Bangalore, Karnataka, India",
  "hyderabad": "Hyderabad, Telangana, India",
  "new york": "New York, NY, USA",
  "delhi": "Delhi, India"
};
const MOCK_COORD_LOOKUP = [
  { lat: 12.9716, lng: 77.5946, name: "Bangalore, Karnataka, India" },
  { lat: 17.3850, lng: 78.4867, name: "Hyderabad, Telangana, India" },
  { lat: 28.6139, lng: 77.2090, name: "Delhi, India" },
  { lat: 40.7128, lng: -74.0060, name: "New York, NY, USA" }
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

  // Load config from public/config.json
  useEffect(() => {
    fetch('/config.json')
      .then((res) => res.json())
      .then((cfg) => {
        setMockGoogleMaps(!!cfg.mockGoogleMaps);
      })
      .catch(() => {
        setMockGoogleMaps(false);
      });
  }, []);

  // Reset chat to initial state
  const resetChat = () => {
    setMessages([
      { sender: 'bot', text: 'Hi! What service do you need? (e.g., plumber, electrician)' }
    ]);
    setInput('');
    setStep('askService');
    setServiceType('');
    setLocation(null);
  };

  const handleSend = async () => {
    if (!input.trim()) return;

    setMessages((prev) => [...prev, { sender: 'user', text: input }]);

    if (step === 'askService') {
      // Send input to backend to extract serviceType using OpenAI
      try {
        const res = await axios.post('/api/extractServiceType', { query: input.trim() });
        const extractedServiceType = res.data.serviceType;
        // Debug: Show what serviceType was extracted
        // setMessages((prev) => [...prev, { sender: 'bot', text: `DEBUG: Extracted serviceType: ${extractedServiceType}` }]);
        if (!extractedServiceType) {
          setMessages((prev) => [
            ...prev,
            { sender: 'bot', text: 'Sorry, I could not identify the service type. Please try again.' }
          ]);
          setInput('');
          return;
        }
        setServiceType(extractedServiceType);
        setMessages((prev) => [
          ...prev,
          { sender: 'bot', text: `Please share your location or type your city.` }
        ]);
        setStep('askLocation');
      } catch (err) {
        setMessages((prev) => [
          ...prev,
          { sender: 'bot', text: 'Error identifying service type.' }
        ]);
      }
    } else if (step === 'askLocation') {
      // Handle manual location entry
      const locationName = await fetchLocationName(null, null, input.trim());
      setResolvedLocationName(locationName);
      await fetchProfessionals(serviceType, null, null, input.trim(), locationName);
      setStep('done');
    }
    setInput('');
  };

  // Handle "Use my current location" button click
  const handleUseCurrentLocation = async () => {
    if (navigator.geolocation) {
      setMessages((prev) => [...prev, { sender: 'user', text: 'Use my current location' }]);
      navigator.geolocation.getCurrentPosition(async (pos) => {
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        setLocation({ lat, lng });
        // Get location name from Google Maps Geocoding API
        const locationName = await fetchLocationName(lat, lng);
        setResolvedLocationName(locationName);
        await fetchProfessionals(serviceType, lat, lng, null, locationName);
        setStep('done');
      }, async () => {
        setMessages((prev) => [
          ...prev,
          { sender: 'bot', text: 'Could not get your location. Please type your city manually.' }
        ]);
      });
    } else {
      setMessages((prev) => [
        ...prev,
        { sender: 'bot', text: 'Geolocation not supported. Please type your city manually.' }
      ]);
    }
  };

  // Fetch location name using Google Maps Geocoding API
  const fetchLocationName = async (lat, lng, city) => {
    if (mockGoogleMaps) {
      // Advanced mock: match city or coordinates
      if (city) {
        const key = city.trim().toLowerCase();
        if (MOCK_CITY_LOOKUP[key]) return MOCK_CITY_LOOKUP[key];
        return `Mocked City: ${city}`;
      }
      if (lat && lng) {
        // Find closest mock coordinate (within ~0.1 deg)
        const found = MOCK_COORD_LOOKUP.find(
          (loc) =>
            Math.abs(loc.lat - lat) < 0.1 && Math.abs(loc.lng - lng) < 0.1
        );
        if (found) return found.name;
        return `Mocked Location (${lat}, ${lng})`;
      }
      return 'Mocked Location';
    }
    try {
      let url = 'https://maps.googleapis.com/maps/api/geocode/json?';
      if (lat && lng) {
        url += `latlng=${lat},${lng}`;
      } else if (city) {
        url += `address=${encodeURIComponent(city)}`;
      } else {
        return '';
      }
      url += `&key=YOUR_GOOGLE_MAPS_API_KEY`; // <-- Replace with your API key
      const res = await axios.get(url);
      if (res.data && res.data.results && res.data.results.length > 0) {
        return res.data.results[0].formatted_address;
      }
      return '';
    } catch {
      return '';
    }
  };

  // Add locationName param to show in results
  const fetchProfessionals = async (service, lat, lng, city, locationName) => {
    try {
      let url = `/api/findProfessionals?serviceType=${encodeURIComponent(service)}`;
      if (lat && lng) {
        url += `&lat=${lat}&lng=${lng}`;
      } else if (city) {
        url += `&city=${encodeURIComponent(city)}`;
      }
      const res = await axios.get(url);
      if (res.data && res.data.length > 0) {
        const professionals = res.data
          .map(
            (pro) =>
              `${pro.name} (${pro.serviceType}) - ${pro.phone} - ${pro.address}`
          )
          .join('\n');
        setMessages((prev) => [
          ...prev,
          {
            sender: 'bot',
            text: `Here are some professionals${locationName ? ' near ' + locationName : ''}:\n${professionals}`
          }
        ]);
      } else {
        setMessages((prev) => [
          ...prev,
          { sender: 'bot', text: 'No professionals found nearby.' }
        ]);
      }
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        { sender: 'bot', text: 'Error contacting server.' }
      ]);
    }
  };

  // Allow sending with Enter key
  const handleInputKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey && input.trim() && step !== 'done') {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="chat-container">
      <div className="chat-box-header">
        <span>Chatbot Demo</span>
        <table className="chat-box-header-actions-table">
          <tbody>
            <tr>
              <td>
                <button
                  className="refresh-icon-btn"
                  onClick={resetChat}
                  title="Refresh chat"
                  tabIndex={0}
                >
                  <svg
                    xmlns="http://www.w3.org/2000/svg"
                    width="22"
                    height="22"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="#fff"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    className="refresh-icon"
                  >
                    <polyline points="23 4 23 10 17 10"></polyline>
                    <path d="M1 20a11 11 0 0 0 17.89-3"></path>
                    <polyline points="1 20 1 14 7 14"></polyline>
                    <path d="M23 4A11 11 0 0 0 6.11 7"></path>
                  </svg>
                </button>
              </td>
              <td>
                <button
                  className="minimize-btn"
                  onClick={() => setMinimized((m) => !m)}
                  title={minimized ? "Maximize chat" : "Minimize chat"}
                  tabIndex={0}
                >
                  {minimized ? (
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><polyline points="6 9 12 15 18 9"></polyline></svg>
                  ) : (
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><polyline points="18 15 12 9 6 15"></polyline></svg>
                  )}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      {!minimized && (
        <>
          <div className="chat-box">
            {messages.map((msg, idx) => (
              <div key={idx} className={msg.sender}>
                {msg.text.split('\n').map((line, i) => (
                  <div key={i}>{line}</div>
                ))}
              </div>
            ))}
          </div>
          <div className="input-box">
            {step === 'askLocation' && (
              <div className="location-options">
                <button 
                  className="location-btn"
                  onClick={handleUseCurrentLocation}
                  disabled={step === 'done'}
                >
                  📍 Use my current location
                </button>
                <div className="location-divider">or</div>
              </div>
            )}
            <div className="input-row">
              <input
                type="text"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={handleInputKeyDown}
                placeholder={
                  step === 'askService'
                    ? 'Type a service (e.g., plumber)...'
                    : step === 'askLocation'
                    ? 'Type your city name...'
                    : ''
                }
                disabled={step === 'done'}
              />
              <button onClick={handleSend} disabled={step === 'done'}>
                Send
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

export default App;

// Simple test utility for development
export function testFetchLocationName() {
  // Test city mock
  fetchLocationName(null, null, "Bangalore").then(console.log); // Bangalore, Karnataka, India
  fetchLocationName(null, null, "UnknownCity").then(console.log); // Mocked City: UnknownCity
  // Test coordinate mock
  fetchLocationName(12.9716, 77.5946, null).then(console.log); // Bangalore, Karnataka, India
  fetchLocationName(0, 0, null).then(console.log); // Mocked Location (0, 0)
}