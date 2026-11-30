import { Outlet } from 'react-router-dom';
import { Header } from './Header';

export function Layout() {
  return (
    <>
      <a className="bw-skip" href="#main">
        Skip to main content
      </a>
      <Header />
      <main id="main" className="bw-main">
        <Outlet />
      </main>
    </>
  );
}
