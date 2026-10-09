import type { Metadata } from "next";
import { Navigation } from "@/components/Navigation";
import "./globals.css";

export const metadata: Metadata = { title: "Open Learning — Your learning, your pace", description: "Read, explore and keep your own learning notes." };
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body><a className="skip" href="#main">Skip to content</a>
    <Navigation /><main id="main">{children}</main>
    <footer>Open Learning <span>Personal learning, wherever you begin.</span></footer>
  </body></html>;
}
