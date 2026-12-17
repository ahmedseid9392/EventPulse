"use client";

import React, { useState } from "react";
import { signInWithEmailAndPassword, signOut } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { auth, db } from "@/lib/firebase";
import { useRouter } from "next/navigation";
import { AlertCircle } from "lucide-react";
import { Button, Input, Card } from "@/components/ui/UIComponents";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<{ title: string; detail: string } | null>(null);
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const userCredential = await signInWithEmailAndPassword(auth, email, password);
      const user = userCredential.user;

      // Check Admin or Organizer Role in Firestore
      const userDoc = await getDoc(doc(db, "users", user.uid));
      if (userDoc.exists()) {
        const data = userDoc.data();
        const role = data.role;
        const isApproved = data.isApproved ?? true;

        if (role === "admin") {
          router.push("/");
        } else if (role === "Organizer") {
          if (isApproved === false) {
            await signOut(auth);
            setError({
              title: "Approval Pending ⏳",
              detail: "Your organizer account registration is currently pending administrator approval."
            });
          } else {
            router.push("/organizer/dashboard");
          }
        } else {
          await signOut(auth);
          setError({
            title: "Access Denied",
            detail: "Only Administrator and Organizer accounts are allowed to log into this portal."
          });
        }
      } else {
        await signOut(auth);
        setError({
          title: "Access Denied",
          detail: "Account profile not found in database."
        });
      }
    } catch (err: unknown) {
      console.error(err);
      const authErr = err as { code?: string; message?: string };
      let detail = "Incorrect email address or password. Please try again.";
      if (authErr.code === "auth/invalid-email") {
        detail = "The email address format is invalid.";
      } else if (authErr.code === "auth/too-many-requests") {
        detail = "Access temporarily blocked due to too many failed attempts. Try again later.";
      } else if (authErr.message) {
        detail = authErr.message;
      }
      setError({
        title: "Authentication Failed",
        detail
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen w-full flex items-center justify-center bg-[#121826] p-4">
      <Card className="w-full max-w-md p-8 shadow-2xl border-[#8B95AB]/30">
        <div className="text-center mb-8">
          <div className="inline-flex p-2 bg-white rounded-2xl text-white mb-4 shadow-lg shadow-black/20">
            <img src="/logo.png" alt="HahuEvents Logo" className="w-16 h-16 rounded-xl object-contain" />
          </div>
          <h1 className="text-2xl font-bold text-[#F2F0EB]">HahuEvents Admin</h1>
          <p className="text-sm text-[#A9B1C2] mt-1">Log in to manage platform events, users and approvals</p>
        </div>

        {error && (
          <div className="mb-6 p-4 bg-red-500/10 border border-red-500/30 rounded-xl text-red-300 text-sm flex gap-3">
            <AlertCircle className="w-5 h-5 text-red-400 shrink-0 mt-0.5" />
            <div>
              <p className="font-bold text-red-400">{error.title}</p>
              <p className="text-xs text-red-300 mt-0.5">{error.detail}</p>
            </div>
          </div>
        )}

        <form onSubmit={handleLogin} className="space-y-5">
          <Input
            label="Admin Email"
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="admin@hahuevents.com"
          />

          <Input
            label="Password"
            type="password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
          />

          <Button
            type="submit"
            disabled={loading}
            className="w-full mt-2"
          >
            {loading ? "Signing in..." : "Log In to Dashboard"}
          </Button>
        </form>
      </Card>
    </div>
  );
}
