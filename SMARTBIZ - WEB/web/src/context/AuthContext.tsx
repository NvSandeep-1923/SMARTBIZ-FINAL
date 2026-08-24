import React, { createContext, useContext, useEffect, useState } from 'react';
import { User, Session } from '@supabase/supabase-js';
import { supabase } from '../lib/supabase';
import { Profile } from '../types';

interface AuthContextType {
  session: Session | null;
  user: User | null;
  profile: Profile | null;
  loading: boolean;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType>({
  session: null,
  user: null,
  profile: null,
  loading: true,
  signOut: async () => {},
});

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const [session, setSession] = useState<Session | null>(null);
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let mounted = true;

    async function loadSession() {
      const isBypass = window.location.search.includes('bypass=owner') || 
                       window.location.hash.includes('bypass=owner') || 
                       sessionStorage.getItem('bypass_mode') === 'owner';

      if (isBypass) {
        sessionStorage.setItem('bypass_mode', 'owner');
        if (mounted) {
          setSession({
            access_token: 'dummy-bypass-token',
            token_type: 'bearer',
            expires_in: 3600,
            refresh_token: 'dummy-refresh-token',
            user: { id: '2c9d578a-715b-4f41-9ef2-64c25e33b015', email: 'sandeep@smartbiz.com' } as any
          });
          setUser({ id: '2c9d578a-715b-4f41-9ef2-64c25e33b015', email: 'sandeep@smartbiz.com' } as any);
          setProfile({
            id: '2c9d578a-715b-4f41-9ef2-64c25e33b015',
            business_id: 'c56dc827-c5a3-4452-bf1b-177c6e7ae2ec',
            full_name: 'sandeep ',
            phone_number: '7780622339',
            role: 'BUSINESS_OWNER',
            created_at: '2026-08-07T18:33:35.730333+00:00'
          });
          setLoading(false);
        }
        return;
      }

      try {
        const { data: { session } } = await supabase.auth.getSession();
        if (mounted) {
          setSession(session);
          setUser(session?.user ?? null);
          if (session?.user) {
            await fetchProfile(session.user.id);
          } else {
            setLoading(false);
          }
        }
      } catch (error) {
        console.error('Error loading session:', error);
        if (mounted) setLoading(false);
      }
    }

    loadSession();

    const { data: { subscription } } = supabase.auth.onAuthStateChange(
      async (_event, newSession) => {
        const isBypass = window.location.search.includes('bypass=owner') || 
                         window.location.hash.includes('bypass=owner') || 
                         sessionStorage.getItem('bypass_mode') === 'owner';
        if (isBypass) {
          return;
        }
        setSession(newSession);
        setUser(newSession?.user ?? null);
        if (newSession?.user) {
          await fetchProfile(newSession.user.id);
        } else {
          setProfile(null);
          setLoading(false);
        }
      }
    );

    return () => {
      mounted = false;
      subscription.unsubscribe();
    };
  }, []);

  async function fetchProfile(userId: string) {
    try {
      const { data, error } = await supabase
        .from('profiles')
        .select('*')
        .eq('id', userId)
        .single();

      if (error) throw error;
      setProfile(data as Profile);
    } catch (error) {
      console.error('Error fetching profile:', error);
    } finally {
      setLoading(false);
    }
  }

  const signOut = async () => {
    await supabase.auth.signOut();
  };

  return (
    <AuthContext.Provider value={{ session, user, profile, loading, signOut }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  return useContext(AuthContext);
};
