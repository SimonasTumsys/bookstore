import { Checkbox, Select, SelectItem, TextInput } from '@carbon/react';
import type { Address, AddressInput } from '../api/types';
import type { FieldErrors } from '../utils/validation';

const COUNTRY_CODES = ['+91', '+1', '+44', '+61', '+49', '+65', '+971'];
const COUNTRIES = ['India', 'United States', 'United Kingdom', 'Australia', 'Germany', 'Singapore'];

interface Props {
  value: AddressInput;
  errors: FieldErrors;
  savedAddress?: Address;
  useSaved: boolean;
  saveAddress: boolean;
  onUseSavedChange: (checked: boolean) => void;
  onSaveAddressChange: (checked: boolean) => void;
  onChange: (next: AddressInput) => void;
}

export function AddressForm({
  value,
  errors,
  savedAddress,
  useSaved,
  saveAddress,
  onUseSavedChange,
  onSaveAddressChange,
  onChange,
}: Props) {
  const text = (key: keyof AddressInput) => ({
    value: value[key] ?? '',
    invalid: Boolean(errors[key]),
    invalidText: errors[key],
    disabled: useSaved,
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => onChange({ ...value, [key]: e.target.value }),
  });

  return (
    <section className="bw-panel" aria-labelledby="address-heading">
      <div className="bw-address">
        <h2 id="address-heading">Address</h2>
        <div className="span-6">
          <Checkbox
            id="use-saved"
            labelText="Use Saved Address"
            checked={useSaved}
            disabled={!savedAddress}
            onChange={(_e, { checked }) => onUseSavedChange(checked)}
          />
        </div>
        <div className="span-2">
          <TextInput id="firstName" labelText="First Name" placeholder="First Name" maxLength={60} autoComplete="given-name" {...text('firstName')} />
        </div>
        <div className="span-2">
          <TextInput id="lastName" labelText="Last Name" placeholder="Last Name" maxLength={60} autoComplete="family-name" {...text('lastName')} />
        </div>
        <div className="span-2">
          <TextInput id="addressLine1" labelText="Address" placeholder="Address" maxLength={200} autoComplete="address-line1" {...text('addressLine1')} />
        </div>
        <div className="span-2">
          <TextInput id="addressLine2" labelText="Address Line 2" placeholder="Address Line 2" maxLength={200} autoComplete="address-line2" {...text('addressLine2')} />
        </div>
        <div className="span-2">
          <TextInput id="email" type="email" labelText="e-mail" placeholder="e-mail" maxLength={120} autoComplete="email" {...text('email')} />
        </div>
        <div className="span-2">
          <TextInput id="city" labelText="City" placeholder="City" maxLength={80} autoComplete="address-level2" {...text('city')} />
        </div>
        <div className="span-2">
          <TextInput id="pin" labelText="Pin" placeholder="000000" maxLength={6} inputMode="numeric" autoComplete="postal-code" {...text('pin')} />
        </div>
        <div className="span-3">
          <div className="bw-phone">
            <Select
              id="phoneCountryCode"
              labelText="Country code"
              value={value.phoneCountryCode}
              disabled={useSaved}
              invalid={Boolean(errors.phoneCountryCode)}
              invalidText={errors.phoneCountryCode}
              onChange={(e) => onChange({ ...value, phoneCountryCode: e.target.value })}
            >
              {COUNTRY_CODES.map((c) => (
                <SelectItem key={c} value={c} text={c} />
              ))}
            </Select>
            <TextInput id="phoneNumber" labelText="Phone Number" placeholder="12345567890" maxLength={14} inputMode="tel" autoComplete="tel-national" {...text('phoneNumber')} />
          </div>
        </div>
        <div className="span-2">
          <TextInput id="state" labelText="State" placeholder="State" maxLength={80} autoComplete="address-level1" {...text('state')} />
        </div>
        <div className="span-1">
          <Select
            id="country"
            labelText="Country"
            value={value.country}
            disabled={useSaved}
            invalid={Boolean(errors.country)}
            invalidText={errors.country}
            onChange={(e) => onChange({ ...value, country: e.target.value })}
          >
            {COUNTRIES.map((c) => (
              <SelectItem key={c} value={c} text={c} />
            ))}
          </Select>
        </div>
        <div className="span-6">
          <Checkbox
            id="save-address"
            labelText="Save this address for next time"
            checked={saveAddress}
            disabled={useSaved}
            onChange={(_e, { checked }) => onSaveAddressChange(checked)}
          />
        </div>
      </div>
    </section>
  );
}
