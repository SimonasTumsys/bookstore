import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Book, ShoppingCart, UserAvatar } from '@carbon/icons-react';
import { useAuth } from '../context/AuthContext';

export function Header() {
  const { member, isGuest, displayName, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const count = member?.cartItemCount ?? 0;

  const onLogout = async () => {
    setOpen(false);
    await logout();
    navigate('/');
  };

  return (
    <header className="bw-header">
      <Link to="/" className="bw-brand">
        <Book size={20} aria-hidden="true" />
        <span>Book Worm</span>
      </Link>
      <nav className="bw-nav" aria-label="Main">
        <NavLink to="/orders">My Orders</NavLink>
        <NavLink to="/wishlist">My Wishlist</NavLink>
        <NavLink to="/writers">My Writers</NavLink>
      </nav>
      <div className="bw-header__actions">
        <Link
          to="/cart"
          className="bw-icon-btn"
          aria-label={`Shopping cart, ${count} item${count === 1 ? '' : 's'}`}
        >
          <ShoppingCart size={20} />
          {count > 0 && (
            <span className="bw-badge" aria-hidden="true">
              {count}
            </span>
          )}
        </Link>
        <button
          type="button"
          className="bw-icon-btn"
          aria-label="User menu"
          aria-haspopup="menu"
          aria-expanded={open}
          onClick={() => setOpen((o) => !o)}
          onKeyDown={(e) => {
            if (e.key === 'Escape') setOpen(false);
          }}
        >
          <UserAvatar size={20} />
        </button>
        {open && (
          <div className="bw-user-menu" role="menu" aria-label="User menu">
            <div className="bw-user-menu__name">{displayName}</div>
            {isGuest ? (
              <Link to="/login" role="menuitem" onClick={() => setOpen(false)}>
                Log in
              </Link>
            ) : (
              <button type="button" role="menuitem" onClick={onLogout}>
                Log out
              </button>
            )}
          </div>
        )}
      </div>
    </header>
  );
}
