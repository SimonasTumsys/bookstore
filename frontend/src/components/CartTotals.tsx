import { useState } from 'react';
import { Button, NumberInput, TextInput } from '@carbon/react';
import { ArrowRight } from '@carbon/icons-react';
import type { Totals } from '../api/types';
import { errorMessage } from '../api/client';
import { formatMoney, formatMoney2 } from '../utils/format';
import { validateCoupon } from '../utils/validation';

interface Props {
  totals: Totals;
  giftBalance: number;
  busy?: boolean;
  payDisabled?: boolean;
  onApplyCoupon: (code: string) => Promise<void>;
  onRemoveCoupon: () => Promise<void>;
  onRedeem: (points: number) => Promise<void>;
  onPay: () => void;
}

export function CartTotals({
  totals,
  giftBalance,
  busy,
  payDisabled,
  onApplyCoupon,
  onRemoveCoupon,
  onRedeem,
  onPay,
}: Props) {
  const [coupon, setCoupon] = useState('');
  const [couponError, setCouponError] = useState<string | null>(null);
  const [points, setPoints] = useState(0);
  const [pointsError, setPointsError] = useState<string | null>(null);

  const apply = async () => {
    const problem = validateCoupon(coupon.trim());
    if (problem) {
      setCouponError(problem);
      return;
    }
    setCouponError(null);
    try {
      await onApplyCoupon(coupon.trim());
      setCoupon('');
    } catch (e) {
      setCouponError(errorMessage(e));
    }
  };

  const remove = async () => {
    setCouponError(null);
    try {
      await onRemoveCoupon();
    } catch (e) {
      setCouponError(errorMessage(e));
    }
  };

  const redeem = async () => {
    setPointsError(null);
    try {
      await onRedeem(points);
    } catch (e) {
      setPointsError(errorMessage(e));
    }
  };

  const redeemed = totals.giftPointsRedeemed ?? 0;

  return (
    <section className="bw-panel bw-total" aria-labelledby="grand-total-heading">
      <img className="bw-total__promo" src="/covers/promo-books.jpg" alt="" />
      <div className="bw-total__body">
        <h2 id="grand-total-heading">Grand Total</h2>
        <div className="bw-total__row">
          <span>
            Price ({totals.itemCount} item{totals.itemCount === 1 ? '' : 's'})
          </span>
          <span>{formatMoney2(totals.price)}</span>
        </div>
        <div className="bw-total__row">
          <span>Tax</span>
          <span>{formatMoney2(totals.tax)}</span>
        </div>
        <div className="bw-total__row">
          <span>Delivery Charges</span>
          <span>{totals.deliveryCharges === 0 ? 'Free' : formatMoney2(totals.deliveryCharges)}</span>
        </div>
        <div className="bw-total__sep" />
        <div className="bw-total__line">
          <TextInput
            id="coupon"
            size="sm"
            labelText="Apply Coupon"
            hideLabel
            placeholder="Apply Coupon"
            value={coupon}
            maxLength={30}
            invalid={Boolean(couponError)}
            invalidText={couponError ?? ''}
            onChange={(e) => setCoupon(e.target.value)}
          />
          <Button size="sm" onClick={apply} disabled={busy || !coupon.trim()}>
            Apply
          </Button>
        </div>
        {totals.couponCode && (
          <div className="bw-total__row">
            <span>Coupon {totals.couponCode}</span>
            <Button kind="ghost" size="sm" onClick={remove} disabled={busy}>
              Remove
            </Button>
          </div>
        )}
        <div className="bw-total__row">
          <span>Discount</span>
          <span>{formatMoney(totals.discount)}</span>
        </div>
        <div className="bw-total__line">
          <NumberInput
            id="gift-points"
            size="sm"
            label={`Gift points (balance ${giftBalance})`}
            min={0}
            max={giftBalance}
            step={1}
            value={points}
            allowEmpty={false}
            invalid={Boolean(pointsError)}
            invalidText={pointsError ?? ''}
            onChange={(_e, state) => {
              const n = Number(state.value);
              setPoints(Number.isFinite(n) ? Math.max(0, Math.floor(n)) : 0);
            }}
          />
          <Button size="sm" kind="secondary" onClick={redeem} disabled={busy}>
            Redeem
          </Button>
        </div>
        <div className="bw-total__row">
          <span>Gift points {redeemed > 0 ? `(${redeemed})` : ''}</span>
          <span>{formatMoney(totals.giftPointsValue)}</span>
        </div>
        <div className="bw-total__sep" />
        <div className="bw-total__row bw-total__amount">
          <span>Total Amount</span>
          <span>{formatMoney(totals.total)}</span>
        </div>
        <Button renderIcon={ArrowRight} onClick={onPay} disabled={busy || payDisabled}>
          Pay Now
        </Button>
      </div>
    </section>
  );
}
