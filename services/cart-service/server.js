const express = require('express');
const app = express();
app.use(express.json());
const SERVICE = 'cart-service';
const PRICING_SERVICE_URL = process.env.PRICING_SERVICE_URL || 'http://localhost:8102';
const carts = new Map();

app.get('/health', (_req, res) => res.json({ service: SERVICE, status: 'UP' }));
app.get('/api/v1/cart/:id', (req, res) => {
  const cart = carts.get(req.params.id);
  if (!cart) return res.status(404).json({ service: SERVICE, error: 'CART_NOT_FOUND' });
  return res.json(cart);
});

app.post('/api/v1/cart', async (req, res) => {
  const { cartId, productId, quantity, unitPrice, priceVersion } = req.body;
  if (!cartId || !productId || !Number.isInteger(quantity) || quantity <= 0 || !Number.isFinite(Number(unitPrice)) || !Number.isInteger(priceVersion)) {
    return res.status(400).json({ service: SERVICE, error: 'INVALID_CART_ITEM', message: 'cartId, productId, positive quantity, unitPrice and integer priceVersion are required' });
  }
  try {
    const response = await fetch(`${PRICING_SERVICE_URL}/api/v1/pricing/${encodeURIComponent(productId)}`);
    if (!response.ok) return res.status(response.status === 404 ? 404 : 502).json({ service: SERVICE, error: 'PRICE_LOOKUP_FAILED' });
    const current = await response.json();
    if (Number(current.priceVersion) !== priceVersion || Math.abs(Number(current.amount) - Number(unitPrice)) > 0.0001) {
      return res.status(409).json({ service: SERVICE, error: 'STALE_PRICE', message: 'Cart price is outdated; refresh the product price', expectedPriceVersion: current.priceVersion, currentPrice: current.amount, currency: current.currency });
    }
    const cart = { service: SERVICE, cartId, productId, quantity, unitPrice: Number(unitPrice), priceVersion, currency: current.currency, subtotal: Number((quantity * Number(unitPrice)).toFixed(2)), status: 'VALIDATED' };
    carts.set(cartId, cart);
    return res.status(201).json(cart);
  } catch (error) {
    return res.status(503).json({ service: SERVICE, error: 'PRICING_SERVICE_UNAVAILABLE', message: error.message });
  }
});

const port = process.env.PORT || 8104;
app.listen(port, () => console.log(`${SERVICE} listening on ${port}`));
