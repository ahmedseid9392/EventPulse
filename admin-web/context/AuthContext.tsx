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
  role: string;
  loading: boolean;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType>({
  user: null,
  userData: null,
  isAdmin: false,
  isOrganizer: false,
  role: "",
  loading: true,
  logout: async () => {},
});

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const [user, setUser] = useState<User | null>(null);
  const [userData, setUserData] = useState<Record<string, unknown> | null>(null);
  const [isAdmin, setIsAdmin] = useState<boolean>(false);
  const [isOrganizer, setIsOrganizer] = useState<boolean>(false);
  const [role, setRole] = useState<string>("");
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
            setRole(userRole);
            setIsAdmin(userRole === "admin");
            setIsOrganizer(userRole === "Organizer");
          } else {
            setIsAdmin(false);
            setIsOrganizer(false);
            setRole("");
          }
        } catch (error) {
          console.error("Error fetching user data:", error);
          setIsAdmin(false);
          setIsOrganizer(false);
          setRole("");
        }
      } else {
        setUserData(null);
        setIsAdmin(false);
        setIsOrganizer(false);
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
    setRole("");
  };

  return (
    <AuthContext.Provider value={{ user, userData, isAdmin, isOrganizer, role, loading, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
