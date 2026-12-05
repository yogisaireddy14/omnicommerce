const express = require('express');
const app = express();
app.use(express.json());
const SERVICE = 'notification-service';
const events = [];
app.get('/health', (_req, res) => res.json({ service: SERVICE, status: 'UP' }));
app.get('/api/v1/notification/:id', (req, res) => res.json({ service: SERVICE, id: req.params.id, status: 'FOUND' }));
app.post('/api/v1/notification', (req, res) => {
  const event = req.body;
  if (event.eventType !== 'InventoryReservationExpired' || !event.reservationId || !event.orderId) {
    return res.status(400).json({ service: SERVICE, error: 'INVALID_RESERVATION_EXPIRY_EVENT' });
  }
  const notification = { notificationId: `notif-${Date.now()}`, recipient: event.customerId || 'order-owner', template: 'RESERVATION_EXPIRED', reservationId: event.reservationId, orderId: event.orderId, status: 'QUEUED', createdAt: new Date().toISOString() };
  events.push(notification);
  return res.status(202).json({ service: SERVICE, accepted: true, notification });
});
app.get('/api/v1/notifications', (_req, res) => res.json({ service: SERVICE, items: events }));
const port = process.env.PORT || 8110;
app.listen(port, () => console.log(`${SERVICE} listening on ${port}`));
