const express = require('express');
const cors = require('cors');
const crypto = require('crypto');

const app = express();
const PORT = process.env.PORT || 3000;

app.use(cors());
app.use(express.json());

// In-memory store for university demonstration & Postman testing
const users = [
  {
    userId: 'usr_demo_001',
    name: 'Alex Morgan',
    email: 'student@campus.edu',
    passwordHash: crypto.createHash('sha256').update('CampusLostFound_Salt_2026Campus@123').digest('hex'),
    studentId: 'CS-2026-104'
  }
];

const items = [
  {
    itemId: 'itm_remote_201',
    title: 'Wireless Logitech Mouse',
    description: 'Dark gray MX Anywhere mouse found near Library Printer Station 2.',
    category: 'Electronics',
    itemType: 'FOUND',
    location: 'Main Library - 1st Floor Print Zone',
    imagePath: '',
    date: '2026-12-14',
    status: 'OPEN',
    userId: 'usr_remote_01',
    reporterName: 'Campus Security Desk',
    reporterEmail: 'security@campus.edu',
    latitude: 37.4279,
    longitude: -122.1675
  }
];

const recoveryRequests = [];

function hashPassword(raw) {
  return crypto.createHash('sha256').update('CampusLostFound_Salt_2026' + raw).digest('hex');
}

// Health check
app.get('/api/health', (req, res) => {
  res.json({ success: true, message: 'CampusLostFound API is running', data: { status: 'OK' } });
});

// Auth endpoints
app.post('/api/auth/register', (req, res) => {
  const { name, email, password, studentId } = req.body;
  if (!name || !email || !password) {
    return res.status(400).json({ success: false, message: 'Validation failed', error: 'name, email, and password are required' });
  }
  const normalized = email.trim().toLowerCase();
  if (users.some(u => u.email === normalized)) {
    return res.status(409).json({ success: false, message: 'Email already registered', error: 'CONFLICT' });
  }
  const user = {
    userId: 'usr_' + Date.now(),
    name: name.trim(),
    email: normalized,
    passwordHash: hashPassword(password),
    studentId: studentId || 'CAMPUS-2026'
  };
  users.push(user);
  res.status(201).json({
    success: true,
    message: 'Registration successful',
    data: { userId: user.userId, name: user.name, email: user.email, token: 'jwt_demo_' + user.userId }
  });
});

app.post('/api/auth/login', (req, res) => {
  const { email, password } = req.body;
  if (!email || !password) {
    return res.status(400).json({ success: false, message: 'Email and password required', error: 'BAD_REQUEST' });
  }
  const user = users.find(u => u.email === email.trim().toLowerCase() && u.passwordHash === hashPassword(password));
  if (!user) {
    return res.status(401).json({ success: false, message: 'Invalid credentials', error: 'UNAUTHORIZED' });
  }
  res.json({
    success: true,
    message: 'Login successful',
    data: { userId: user.userId, name: user.name, email: user.email, token: 'jwt_demo_' + user.userId }
  });
});

// Items endpoints
app.get('/api/items', (req, res) => {
  const { type, category, q } = req.query;
  let filtered = [...items];
  if (type) filtered = filtered.filter(i => i.itemType.toUpperCase() === type.toUpperCase());
  if (category && category !== 'All') filtered = filtered.filter(i => i.category.toLowerCase() === category.toLowerCase());
  if (q) {
    const query = q.toLowerCase();
    filtered = filtered.filter(i =>
      (i.title + ' ' + i.description + ' ' + i.location).toLowerCase().includes(query)
    );
  }
  res.json({ success: true, message: 'Items retrieved', data: filtered });
});

app.get('/api/items/:id', (req, res) => {
  const item = items.find(i => i.itemId === req.params.id);
  if (!item) return res.status(404).json({ success: false, message: 'Item not found', error: 'NOT_FOUND' });
  res.json({ success: true, message: 'Item retrieved', data: item });
});

app.post('/api/items', (req, res) => {
  const body = req.body;
  if (!body.title || !body.location) {
    return res.status(400).json({ success: false, message: 'Title and location required', error: 'BAD_REQUEST' });
  }
  const item = {
    itemId: body.itemId || 'itm_' + Date.now(),
    title: body.title,
    description: body.description || '',
    category: body.category || 'Other',
    itemType: body.itemType || 'LOST',
    location: body.location,
    imagePath: body.imagePath || '',
    date: body.date || new Date().toISOString().slice(0, 10),
    status: body.status || 'OPEN',
    userId: body.userId || 'usr_demo_001',
    reporterName: body.reporterName || 'Campus Student',
    reporterEmail: body.reporterEmail || 'student@campus.edu',
    latitude: body.latitude || 37.4275,
    longitude: body.longitude || -122.1697
  };
  const existingIdx = items.findIndex(i => i.itemId === item.itemId);
  if (existingIdx >= 0) {
    items[existingIdx] = item;
  } else {
    items.unshift(item);
  }
  res.status(201).json({ success: true, message: 'Item saved', data: item });
});

app.put('/api/items/:id', (req, res) => {
  const idx = items.findIndex(i => i.itemId === req.params.id);
  if (idx < 0) return res.status(404).json({ success: false, message: 'Item not found', error: 'NOT_FOUND' });
  items[idx] = { ...items[idx], ...req.body, itemId: req.params.id };
  res.json({ success: true, message: 'Item updated', data: items[idx] });
});

app.patch('/api/items/:id/recover', (req, res) => {
  const item = items.find(i => i.itemId === req.params.id);
  if (!item) return res.status(404).json({ success: false, message: 'Item not found', error: 'NOT_FOUND' });
  item.status = 'RECOVERED';
  res.json({ success: true, message: 'Item marked as recovered', data: item });
});

app.delete('/api/items/:id', (req, res) => {
  const idx = items.findIndex(i => i.itemId === req.params.id);
  if (idx < 0) return res.status(404).json({ success: false, message: 'Item not found', error: 'NOT_FOUND' });
  items.splice(idx, 1);
  res.json({ success: true, message: 'Item deleted', data: null });
});

app.post('/api/items/:id/recovery-requests', (req, res) => {
  const request = {
    requestId: 'req_' + Date.now(),
    itemId: req.params.id,
    requesterId: req.body.requesterId || 'usr_demo_001',
    requesterName: req.body.requesterName || 'Campus Student',
    message: req.body.message || '',
    requestStatus: 'PENDING',
    createdAt: new Date().toISOString()
  };
  recoveryRequests.push(request);
  res.status(201).json({ success: true, message: 'Recovery request submitted', data: request });
});

app.listen(PORT, () => {
  console.log(`CampusLostFound REST API running on http://localhost:${PORT}/api`);
});
