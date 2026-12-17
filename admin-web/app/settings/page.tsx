"use client";

import React, { useEffect, useState } from "react";
import { doc, getDoc, setDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Settings, Save, CheckCircle2, DollarSign } from "lucide-react";
import { PageHeader, Card, Button, Input } from "@/components/ui/UIComponents";

export default function AdminSettingsPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [monthlyPrice, setMonthlyPrice] = useState("500");
  const [sixMonthPrice, setSixMonthPrice] = useState("2000");
  const [oneYearPrice, setOneYearPrice] = useState("4500");

  const [saving, setSaving] = useState(false);
  const [successMsg, setSuccessMsg] = useState("");

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    const fetchPlans = async () => {
      try {
        const docRef = doc(db, "settings", "subscription_plans");
        const docSnap = await getDoc(docRef);
        if (docSnap.exists()) {
          const data = docSnap.data();
          if (data.monthly) setMonthlyPrice(String(data.monthly));
          if (data.sixMonth) setSixMonthPrice(String(data.sixMonth));
          if (data.oneYear) setOneYearPrice(String(data.oneYear));
        }
      } catch (err) {
        console.error("Error loading subscription settings:", err);
      }
    };

    fetchPlans();
  }, [user, isAdmin]);

  const handleSaveSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setSuccessMsg("");

    try {
      await setDoc(doc(db, "settings", "subscription_plans"), {
        monthly: parseFloat(monthlyPrice) || 500,
        sixMonth: parseFloat(sixMonthPrice) || 2000,
        oneYear: parseFloat(oneYearPrice) || 4500,
        updatedAt: Date.now(),
      });
      setSuccessMsg("Subscription pricing plans updated successfully!");
    } catch (err) {
      console.error(err);
      alert("Failed to save settings.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="p-6 md:p-8 space-y-8 max-w-5xl mx-auto">
      <PageHeader
        title="Admin System Settings"
        subtitle="Manage organizer subscription plans, pricing rates, and platform configuration"
      />

      {successMsg && (
        <div className="p-4 bg-emerald-500/10 border border-emerald-500/30 rounded-xl text-emerald-300 text-sm flex gap-3 items-center">
          <CheckCircle2 className="w-5 h-5 text-emerald-400 shrink-0" />
          <span>{successMsg}</span>
        </div>
      )}

      <Card className="p-6 md:p-8 space-y-6">
        <div className="border-b border-[#64748B]/20 pb-4">
          <div className="flex items-center gap-2 text-[#FB923C]">
            <DollarSign className="w-5 h-5" />
            <h2 className="text-xl font-bold text-[#F8FAFC]">Organizer Subscription Pricing Plans</h2>
          </div>
          <p className="text-xs text-[#94A3B8] mt-1">
            Set and edit rates for organizer subscription tiers in Ethiopian Birr (ETB). Changes synchronize automatically with the mobile app.
          </p>
        </div>

        <form onSubmit={handleSaveSettings} className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-slate-900/60 p-5 rounded-xl border border-[#64748B]/20 space-y-3">
              <div>
                <h3 className="font-bold text-[#F8FAFC]">Monthly Plan</h3>
                <p className="text-xs text-[#94A3B8]">30 days validity • Unlimited Events</p>
              </div>
              <Input
                label="Price (ETB)"
                type="number"
                value={monthlyPrice}
                onChange={(e) => setMonthlyPrice(e.target.value)}
                placeholder="500"
                required
              />
            </div>

            <div className="bg-slate-900/60 p-5 rounded-xl border border-[#64748B]/20 space-y-3">
              <div>
                <h3 className="font-bold text-[#F8FAFC]">6-Month Plan</h3>
                <p className="text-xs text-[#94A3B8]">180 days validity • Unlimited Events</p>
              </div>
              <Input
                label="Price (ETB)"
                type="number"
                value={sixMonthPrice}
                onChange={(e) => setSixMonthPrice(e.target.value)}
                placeholder="2000"
                required
              />
            </div>

            <div className="bg-slate-900/60 p-5 rounded-xl border border-[#64748B]/20 space-y-3">
              <div>
                <h3 className="font-bold text-[#F8FAFC]">1-Year Plan</h3>
                <p className="text-xs text-[#94A3B8]">365 days validity • Unlimited Events</p>
              </div>
              <Input
                label="Price (ETB)"
                type="number"
                value={oneYearPrice}
                onChange={(e) => setOneYearPrice(e.target.value)}
                placeholder="4500"
                required
              />
            </div>
          </div>

          <div className="pt-4 flex justify-end">
            <Button type="submit" disabled={saving} className="px-8">
              <Save className="w-4 h-4 mr-2" />
              {saving ? "Saving Changes..." : "Save Subscription Pricing"}
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
