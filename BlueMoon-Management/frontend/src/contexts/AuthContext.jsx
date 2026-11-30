import {createContext,useEffect,useState} from 'react';
import * as auth from '../services/authService';
export const AuthContext=createContext(null);
export function AuthProvider({children}){
 const [user,setUser]=useState(null),[loading,setLoading]=useState(true);
 function logout(){sessionStorage.removeItem('token');setUser(null);}
 useEffect(()=>{
  window.addEventListener('auth-expired',logout);
  if(sessionStorage.getItem('token')) auth.getProfile().then(setUser).catch(logout).finally(()=>setLoading(false));
  else setLoading(false);
  return ()=>window.removeEventListener('auth-expired',logout);
 },[]);
 async function login(data){const result=await auth.login(data);sessionStorage.setItem('token',result.token);setUser(result.user);}
 return <AuthContext.Provider value={{user,setUser,loading,login,logout}}>{children}</AuthContext.Provider>;
}
