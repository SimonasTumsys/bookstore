import { useState } from 'react';
import { Button, PasswordInput, TextInput } from '@carbon/react';
import { ArrowRight } from '@carbon/icons-react';
import type { PaymentMethod, PaymentRequest } from '../api/types';
import { formatCardNumber, formatExpiry, validatePayment, type FieldErrors } from '../utils/validation';

const PAYMENT_TABS: { method: PaymentMethod; label: string }[] = [
  { method: 'CREDIT_CARD', label: 'Credit Card' },
  { method: 'DEBIT_CARD', label: 'Debit card' },
  { method: 'UPI', label: 'UPI' },
  { method: 'WALLET', label: 'Wallet' },
];

interface Props {
  busy?: boolean;
  /** Called with a validated request. The form clears its fields afterwards. */
  onSubmit: (request: PaymentRequest) => Promise<void> | void;
}

const BLANK = { cardNumber: '', nameOnCard: '', cvv: '', expiry: '', upiId: '', walletId: '' };

/**
 * Card data lives only in this component's state. It is never logged or stored. The CVV is cleared on submit and
 * the rest leaves with the component when the payment succeeds and the page navigates away.
 */
export function PaymentForm({ busy, onSubmit }: Props) {
  const [method, setMethod] = useState<PaymentMethod>('CREDIT_CARD');
  const [values, setValues] = useState(BLANK);
  const [errors, setErrors] = useState<FieldErrors>({});
  const isCard = method === 'CREDIT_CARD' || method === 'DEBIT_CARD';

  const set = (key: keyof typeof BLANK, v: string) => setValues((s) => ({ ...s, [key]: v }));
  const err = (key: string) => ({ invalid: Boolean(errors[key]), invalidText: errors[key] });

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const request: PaymentRequest = { method, ...values };
    const found = validatePayment(method, request);
    setErrors(found);
    if (Object.keys(found).length > 0) return;
    const payload: PaymentRequest = isCard
      ? { method, cardNumber: values.cardNumber, nameOnCard: values.nameOnCard.trim(), cvv: values.cvv, expiry: values.expiry }
      : method === 'UPI'
        ? { method, upiId: values.upiId }
        : { method, walletId: values.walletId.trim() };
    // Only the CVV is cleared right away. The rest stays so a declined payment can be retried without retyping.
    setValues((s) => ({ ...s, cvv: '' }));
    await onSubmit(payload);
  };

  const onTabKey = (e: React.KeyboardEvent, index: number) => {
    const delta = e.key === 'ArrowDown' ? 1 : e.key === 'ArrowUp' ? -1 : 0;
    if (!delta) return;
    e.preventDefault();
    const next = PAYMENT_TABS[(index + delta + PAYMENT_TABS.length) % PAYMENT_TABS.length];
    setMethod(next.method);
    setErrors({});
    document.getElementById(`pay-tab-${next.method}`)?.focus();
  };

  return (
    <div className="bw-pay__layout">
      <div className="bw-pay__tabs" role="tablist" aria-orientation="vertical" aria-label="Payment method">
        {PAYMENT_TABS.map((t, i) => (
          <button
            key={t.method}
            id={`pay-tab-${t.method}`}
            type="button"
            role="tab"
            aria-selected={method === t.method}
            aria-controls="pay-panel"
            tabIndex={method === t.method ? 0 : -1}
            onClick={() => {
              setMethod(t.method);
              setErrors({});
            }}
            onKeyDown={(e) => onTabKey(e, i)}
          >
            {t.label}
          </button>
        ))}
      </div>
      <div className="bw-pay__panel" id="pay-panel" role="tabpanel" aria-labelledby={`pay-tab-${method}`}>
        <form className="bw-pay-form" onSubmit={submit} noValidate autoComplete="off">
          {isCard && (
            <>
              <TextInput
                id="cardNumber"
                labelText="Card Number"
                placeholder="XXXX-XXXX-XXXX-XXXX"
                inputMode="numeric"
                autoComplete="off"
                value={values.cardNumber}
                onChange={(e) => set('cardNumber', formatCardNumber(e.target.value))}
                {...err('cardNumber')}
              />
              <TextInput
                id="nameOnCard"
                labelText="Name on Card"
                placeholder="Name"
                maxLength={80}
                autoComplete="off"
                value={values.nameOnCard}
                onChange={(e) => set('nameOnCard', e.target.value)}
                {...err('nameOnCard')}
              />
              <PasswordInput
                id="cvv"
                labelText="CVV"
                placeholder="XXX"
                maxLength={4}
                inputMode="numeric"
                autoComplete="off"
                value={values.cvv}
                onChange={(e) => set('cvv', e.target.value.replace(/\D/g, ''))}
                {...err('cvv')}
              />
              <TextInput
                id="expiry"
                labelText="Date of Expiry"
                placeholder="MM/YYYY"
                inputMode="numeric"
                autoComplete="off"
                value={values.expiry}
                onChange={(e) => set('expiry', formatExpiry(e.target.value))}
                {...err('expiry')}
              />
            </>
          )}
          {method === 'UPI' && (
            <div className="span-2">
              <TextInput
                id="upiId"
                labelText="UPI ID"
                placeholder="name@bank"
                autoComplete="off"
                value={values.upiId}
                onChange={(e) => set('upiId', e.target.value)}
                {...err('upiId')}
              />
            </div>
          )}
          {method === 'WALLET' && (
            <div className="span-2">
              <TextInput
                id="walletId"
                labelText="Wallet ID"
                placeholder="Wallet ID"
                maxLength={50}
                autoComplete="off"
                value={values.walletId}
                onChange={(e) => set('walletId', e.target.value)}
                {...err('walletId')}
              />
            </div>
          )}
          <div className="bw-pay-form__actions">
            <Button type="submit" renderIcon={ArrowRight} disabled={busy}>
              Pay Now
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
