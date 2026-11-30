import {useState} from 'react';
import {Navigate} from 'react-router-dom';
import useAuth from '../../hooks/useAuth';
import Input from '../../components/common/Input';
import {errorText} from '../../services/api';
export default function Login(){const {user,login,loading}=useAuth();const [form,setForm]=useState({username:'',password:''}),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 async function submit(e){e.preventDefault();setBusy(true);setError('');try{await login(form);}catch(e){setError(errorText(e));}finally{setBusy(false);}}
 if(loading)return null;if(user)return <Navigate to="/members" replace/>;
 return <div className="login-screen"><form className="card p-4 shadow-sm login-card" onSubmit={submit}><div className="brand text-primary mb-3">BlueMoon<span>QUẢN LÝ CHUNG CƯ</span></div><h2 className="h4 mb-4">Đăng nhập</h2>{error&&<div className="alert alert-danger">{error}</div>}<Input label="Tên đăng nhập" autoComplete="username" required value={form.username} onChange={e=>setForm({...form,username:e.target.value})}/><Input label="Mật khẩu" type="password" autoComplete="current-password" required value={form.password} onChange={e=>setForm({...form,password:e.target.value})}/><button className="btn btn-primary w-100" disabled={busy}>{busy?'Đang đăng nhập...':'Đăng nhập'}</button></form></div>;
}
