import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../services/api';
const AuthContext = createContext(null);
const hydrate = (u) => ({ ...u, initials: u.name?.split(/\s+/).map(x => x[0]).join('').toUpperCase() || 'WB' });
export function AuthProvider({ children }) {
 const [user,setUser]=useState(null); const [loading,setLoading]=useState(true); const [error,setError]=useState('');
 useEffect(()=>{if(!localStorage.getItem('workboard.token')){setLoading(false);return;}authApi.me().then(u=>setUser(hydrate(u))).catch(()=>{localStorage.removeItem('workboard.token');setUser(null);}).finally(()=>setLoading(false));},[]);
 const login=async(email,password)=>{setError('');try{const data=await authApi.login(email,password);localStorage.setItem('workboard.token',data.token);setUser(hydrate(await authApi.me()));return true;}catch(e){localStorage.removeItem('workboard.token');setError(e.response?.data?.message||'Unable to sign in. Check your details and API connection.');return false;}};
 const register=async(name,email,password)=>{setError('');try{const data=await authApi.register(name,email,password);localStorage.setItem('workboard.token',data.token);setUser(hydrate(data.user));return true;}catch(e){setError(e.response?.data?.message||'Could not create your account.');return false;}};
 const logout=()=>{localStorage.removeItem('workboard.token');setUser(null);};
 const value=useMemo(()=>({user,loading,login,register,logout,error}),[user,loading,error]);
 return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
export const useAuth=()=>useContext(AuthContext);
