import { Link } from "react-router-dom";
import { Icon } from "../components/Icon";

export default function NotFoundPage() {
  return (
    <div className="page">
      <section className="card empty-panel not-found">
        <span className="empty-icon">
          <Icon name="search" size={26} />
        </span>
        <span className="not-found-code">404</span>
        <h1>Page not found</h1>
        <p>The page you are looking for does not exist or has moved.</p>
        <Link to="/dashboard" className="button button-primary">
          Return to dashboard
        </Link>
      </section>
    </div>
  );
}
