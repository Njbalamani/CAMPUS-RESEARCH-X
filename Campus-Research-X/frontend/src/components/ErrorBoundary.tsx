import { Component } from "react";
import type { ErrorInfo, ReactNode } from "react";
import { Icon } from "./Icon";

interface ErrorBoundaryProps {
  children: ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
  error: Error | null;
}

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = {
    hasError: false,
    error: null
  };

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error("Unhandled application error", error, info);
  }

  private handleReload = () => {
    window.location.reload();
  };

  private handleReset = () => {
    this.setState({ hasError: false, error: null });
  };

  render() {
    if (this.state.hasError) {
      return (
        <div className="error-boundary">
          <div className="error-boundary-card" role="alert">
            <span className="error-boundary-mark" aria-hidden="true">
              <Icon name="warning" size={30} />
            </span>
            <span className="error-boundary-eyebrow">Unexpected error</span>
            <h1>This page could not be rendered</h1>
            <p>
              An unexpected problem interrupted the workspace. Your data is safe. Reload the application to
              continue, or try rendering the page again.
            </p>
            {this.state.error?.message ? (
              <pre className="error-boundary-detail">{this.state.error.message}</pre>
            ) : null}
            <div className="error-boundary-actions">
              <button type="button" className="button button-primary" onClick={this.handleReload}>
                <Icon name="refresh" size={16} />
                Reload application
              </button>
              <button type="button" className="button button-secondary" onClick={this.handleReset}>
                Try again
              </button>
            </div>
            <span className="error-boundary-footer">CampusResearchX</span>
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}
