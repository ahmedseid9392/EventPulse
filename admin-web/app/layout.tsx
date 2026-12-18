import type { Metadata } from "next";
import { Poppins } from "next/font/google";
import "./globals.css";
import { AuthProvider } from "@/context/AuthContext";
import Sidebar from "@/components/Sidebar";

const poppins = Poppins({
  weight: ["300", "400", "500", "600", "700"],
  subsets: ["latin"],
  variable: "--font-poppins",
});

export const metadata: Metadata = {
  title: "HahuEvents Admin Portal",
  description: "Web Admin Management for HahuEvents Platform",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" className={`${poppins.variable} h-full antialiased dark`}>
      <body className="bg-[#0F172A] text-[#F8FAFC] min-h-dvh flex font-sans">
        <AuthProvider>
          <Sidebar />
          <main className="min-w-0 min-h-dvh w-full flex-1 overflow-x-hidden p-4 pb-24 md:p-8">{children}</main>
        </AuthProvider>
      </body>
    </html>
  );
}
