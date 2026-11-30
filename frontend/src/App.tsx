import { Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { PageSkeleton } from './components/Loading';
import { useAuth } from './context/AuthContext';
import { CataloguePage } from './pages/CataloguePage';
import { BookDetailPage } from './pages/BookDetailPage';
import { CartPage } from './pages/CartPage';
import { PaymentPage } from './pages/PaymentPage';
import { ConfirmationPage } from './pages/ConfirmationPage';
import { OrdersPage } from './pages/OrdersPage';
import { WishlistPage } from './pages/WishlistPage';
import { WritersPage } from './pages/WritersPage';
import { LoginPage } from './pages/LoginPage';

export function App() {
  const { ready } = useAuth();
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={ready ? <CataloguePage /> : <PageSkeleton />} />
        <Route path="/books/:id" element={ready ? <BookDetailPage /> : <PageSkeleton />} />
        <Route path="/cart" element={ready ? <CartPage /> : <PageSkeleton />} />
        <Route path="/orders" element={ready ? <OrdersPage /> : <PageSkeleton />} />
        <Route path="/orders/:id/payment" element={ready ? <PaymentPage /> : <PageSkeleton />} />
        <Route path="/orders/:id/confirmation" element={ready ? <ConfirmationPage /> : <PageSkeleton />} />
        <Route path="/wishlist" element={ready ? <WishlistPage /> : <PageSkeleton />} />
        <Route path="/writers" element={ready ? <WritersPage /> : <PageSkeleton />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="*" element={<div className="bw-page"><h1>Page not found</h1></div>} />
      </Route>
    </Routes>
  );
}
