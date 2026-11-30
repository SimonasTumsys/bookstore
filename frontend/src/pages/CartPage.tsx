import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Button } from '@carbon/react';
import { Add, Subtract, TrashCan } from '@carbon/icons-react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import type { Address, AddressInput, CartItem } from '../api/types';
import { AddressForm } from '../components/AddressForm';
import { EMPTY_ADDRESS } from '../utils/address';
import { BookCard } from '../components/BookCard';
import { CartTotals } from '../components/CartTotals';
import { ErrorNotice } from '../components/ErrorNotice';
import { PageSkeleton } from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useAsync } from '../hooks/useAsync';
import { validateAddress, type FieldErrors } from '../utils/validation';

const MAX_QUANTITY = 10;

function Quantity({
  item,
  busy,
  onChange,
  onRemove,
}: {
  item: CartItem;
  busy: boolean;
  onChange: (quantity: number) => void;
  onRemove: () => void;
}) {
  return (
    <div className="bw-order__actions">
      <div className="bw-stepper" role="group" aria-label={`Quantity of ${item.book.title}`}>
        <button
          type="button"
          aria-label="Decrease quantity"
          disabled={busy || item.quantity <= 1}
          onClick={() => onChange(item.quantity - 1)}
        >
          <Subtract />
        </button>
        <output aria-live="polite">{item.quantity}</output>
        <button
          type="button"
          aria-label="Increase quantity"
          disabled={busy || item.quantity >= MAX_QUANTITY}
          onClick={() => onChange(item.quantity + 1)}
        >
          <Add />
        </button>
      </div>
      <Button kind="ghost" size="sm" renderIcon={TrashCan} disabled={busy} onClick={onRemove}>
        Remove
      </Button>
    </div>
  );
}

export function CartPage() {
  const { isGuest, requireLogin } = useAuth();
  const { cart, loading, error, setQuantity, removeItem, applyCoupon, removeCoupon, redeemPoints } = useCart();
  const navigate = useNavigate();
  const addresses = useAsync(`addresses:${isGuest}`, async () =>
    isGuest ? ([] as Address[]) : api.listAddresses(),
  );
  const points = useAsync(`points:${isGuest}`, async () => (isGuest ? { balance: 0 } : api.getGiftPoints()));

  const [address, setAddress] = useState<AddressInput>(EMPTY_ADDRESS);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [useSaved, setUseSaved] = useState(false);
  const [saveAddress, setSaveAddress] = useState(false);
  const [busy, setBusy] = useState(false);
  const [problem, setProblem] = useState<string | null>(null);

  if (isGuest) {
    return (
      <div className="bw-page">
        <h1>Shopping Cart</h1>
        <p>Log in to add books to your cart and check out.</p>
        <Button onClick={requireLogin}>Log in</Button>
      </div>
    );
  }
  if (loading || addresses.data === undefined) return <PageSkeleton />;
  if (error && !cart) {
    return (
      <div className="bw-page">
        <ErrorNotice error={error} />
      </div>
    );
  }

  const items = cart?.items ?? [];
  const saved = addresses.data.find((a) => a.isDefault) ?? addresses.data[0];

  const run = async (action: () => Promise<void>) => {
    setProblem(null);
    setBusy(true);
    try {
      await action();
    } catch (e) {
      setProblem(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const onUseSaved = (checked: boolean) => {
    setUseSaved(checked);
    setErrors({});
    if (checked && saved) {
      setAddress({
        firstName: saved.firstName,
        lastName: saved.lastName,
        addressLine1: saved.addressLine1,
        addressLine2: saved.addressLine2 ?? '',
        email: saved.email,
        city: saved.city,
        pin: saved.pin,
        phoneCountryCode: saved.phoneCountryCode,
        phoneNumber: saved.phoneNumber,
        state: saved.state,
        country: saved.country,
      });
    } else {
      setAddress(EMPTY_ADDRESS);
    }
  };

  const onPay = () =>
    run(async () => {
      if (items.length === 0) {
        setProblem('Your cart is empty.');
        return;
      }
      if (useSaved && saved) {
        const order = await api.checkout({ savedAddressId: saved.id });
        navigate(`/orders/${order.id}/payment`);
        return;
      }
      const found = validateAddress(address);
      setErrors(found);
      if (Object.keys(found).length > 0) {
        setProblem('Please correct the highlighted address fields.');
        return;
      }
      const order = await api.checkout({
        address: { ...address, addressLine2: address.addressLine2?.trim() || undefined },
        saveAddress,
      });
      navigate(`/orders/${order.id}/payment`);
    });

  return (
    <div className="bw-page">
      <nav className="bw-breadcrumb" aria-label="Breadcrumb">
        <ol>
          <li>
            <Link to="/">Home</Link>
          </li>
          <li aria-current="page">Checkout</li>
        </ol>
      </nav>
      <h1>Shopping Cart</h1>
      <ErrorNotice error={problem} />

      {items.length === 0 ? (
        <section className="bw-panel">
          <p>Your cart is empty.</p>
          <Link to="/">Continue your shopping</Link>
        </section>
      ) : (
        <>
          <section className="bw-panel bw-cart-items" aria-label="Items in your cart">
            {items.map((item) => (
              <BookCard
                key={item.book.id}
                book={item.book}
                actions={
                  <Quantity
                    item={item}
                    busy={busy}
                    onChange={(q) => void run(() => setQuantity(item.book.id, q))}
                    onRemove={() => void run(() => removeItem(item.book.id))}
                  />
                }
              />
            ))}
          </section>

          <div className="bw-checkout">
            <AddressForm
              value={address}
              errors={errors}
              savedAddress={saved}
              useSaved={useSaved}
              saveAddress={saveAddress}
              onUseSavedChange={onUseSaved}
              onSaveAddressChange={setSaveAddress}
              onChange={setAddress}
            />
            {cart && (
              <CartTotals
                totals={cart.totals}
                giftBalance={points.data?.balance ?? 0}
                busy={busy}
                onApplyCoupon={applyCoupon}
                onRemoveCoupon={removeCoupon}
                onRedeem={redeemPoints}
                onPay={() => void onPay()}
              />
            )}
          </div>
        </>
      )}
    </div>
  );
}
