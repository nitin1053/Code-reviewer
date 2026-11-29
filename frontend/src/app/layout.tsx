import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Reviewly — AI code review",
  description: "Thoughtful, actionable code reviews powered by Groq.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
