import type { Metadata } from "next";
import { Navigation } from "@/components/Navigation";
import "./globals.css";

export const metadata: Metadata = {
  title: "Open Learning · NileLearn — Your learning, your pace",
  description: "Curriculum-aligned learning, private study notebook, practice, assessments, explainable progress, and virtual laboratory.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>
        <a className="skip" href="#main">Skip to content</a>
        <div className="app-shell">
          <Navigation />
          <div className="app-main">
            <main id="main" className="app-content">{children}</main>
            <footer className="app-footer">
              <div>
                <strong>Open Learning · NileLearn</strong>{" "}
                <span>Personal learning, wherever you begin — independent or connected with tutors and schools.</span>
              </div>
              <span className="muted small">Evidence-based progress · Private study notebook · 2D Virtual Lab</span>
            </footer>
          </div>
        </div>
      </body>
    </html>
  );
}
