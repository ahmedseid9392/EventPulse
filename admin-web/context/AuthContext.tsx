"use client";

import React, { createContext, useContext, useEffect, useState } from "react";
import { User, onAuthStateChanged, signOut } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { auth, db } from "@/lib/firebase";

interface AuthContextType {
  user: User | null;
  userData: Record<string, unknown> | null;
  isAdmin: boolean;
  isOrganizer: boolean;
  isApproved: boolean;
  role: string;
  subscriptionPlan: string;
  subscriptionExpiryDate: number;
  remainingSubscriptionDays: number;
  loading: boolean;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType>({
  user: null,
  userData: null,
  isAdmin: false,
  isOrganizer: false,
  isApproved: false,
  role: "",
  subscriptionPlan: "free",
  subscriptionExpiryDate: 0,
  remainingSubscriptionDays: 0,
  loading: true,
  logout: async () => {},
});

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const [user, setUser] = useState<User | null>(null);
  const [userData, setUserData] = useState<Record<string, unknown> | null>(null);
  const [isAdmin, setIsAdmin] = useState<boolean>(false);
  const [isOrganizer, setIsOrganizer] = useState<boolean>(false);
  const [isApproved, setIsApproved] = useState<boolean>(false);
  const [role, setRole] = useState<string>("");
  const [subscriptionPlan, setSubscriptionPlan] = useState<string>("free");
  const [subscriptionExpiryDate, setSubscriptionExpiryDate] = useState<number>(0);
  const [remainingSubscriptionDays, setRemainingSubscriptionDays] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    const unsubscribe = onAuthStateChanged(auth, async (currentUser) => {
      setUser(currentUser);
      if (currentUser) {
        try {
          const userDoc = await getDoc(doc(db, "users", currentUser.uid));
          if (userDoc.exists()) {
            const data = userDoc.data();
            setUserData(data);
            const userRole = (data.role as string) || "";
            const approved = (data.isApproved as boolean) ?? true;
            const subPlan = (data.subscriptionPlan as string) || "free";
            const expiry = (data.subscriptionExpiryDate as number) || 0;

            setRole(userRole);
            setIsApproved(approved);
            setIsAdmin(userRole === "admin");
            setIsOrganizer(userRole === "Organizer");
            setSubscriptionPlan(subPlan);
            setSubscriptionExpiryDate(expiry);

            if (expiry > Date.now()) {
              const days = Math.max(1, Math.ceil((expiry - Date.now()) / (1000 * 60 * 60 * 24)));
              setRemainingSubscriptionDays(days);
            } else {
              setRemainingSubscriptionDays(0);
            }
          } else {
            setIsAdmin(false);
            setIsOrganizer(false);
            setIsApproved(false);
            setRole("");
          }
        } catch (error) {
          console.error("Error fetching user data:", error);
          setIsAdmin(false);
          setIsOrganizer(false);
          setIsApproved(false);
          setRole("");
        }
      } else {
        setUserData(null);
        setIsAdmin(false);
        setIsOrganizer(false);
        setIsApproved(false);
        setRole("");
      }
      setLoading(false);
    });

    return () => unsubscribe();
  }, []);

  const logout = async () => {
    await signOut(auth);
    setUser(null);
    setUserData(null);
    setIsAdmin(false);
    setIsOrganizer(false);
    setIsApproved(false);
    setRole("");
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        userData,
        isAdmin,
        isOrganizer,
        isApproved,
        role,
        subscriptionPlan,
        subscriptionExpiryDate,
        remainingSubscriptionDays,
        loading,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
