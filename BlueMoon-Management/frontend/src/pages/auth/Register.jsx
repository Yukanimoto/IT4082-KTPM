import {useState} from 'react';
import {Navigate} from 'react-router-dom';
import Input from '../../components/common/Input';
import useAuth from '../../hooks/useAuth';
import {register} from '../../services/authService';
import {errorText} from '../../services/api';
const empty={username:'',fullName:'',email:'',phone:'',password:''};
export default function Register(){const {user}=useAuth();const [form,setForm]=useState(empty),[message,setMessage]=useState(''),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 if(user.role!=='ADMIN')return <Navigate to="/members" replace/>;
 async function submit(e){e.preventDefault();setBusy(true);setError('');setMessage('');try{await register(form);setMessage('Đã tạo tài khoản nhân viên.');setForm(empty);}catch(e){setError(errorText(e));}finally{setBusy(false);}}
 return <><h1>Đăng ký tài khoản</h1><form className="card p-4 form-card" onSubmit={submit}>{message&&<div className="alert alert-success">{message}</div>}{error&&<div className="alert alert-danger">{error}</div>}{[['username','Tên đăng nhập','text'],['fullName','Họ và tên','text'],['email','Email','email'],['phone','Số điện thoại','tel'],['password','Mật khẩu','password']].map(([key,label,type])=><Input key={key} label={label} type={type} autoComplete={key==='password'?'new-password':'off'} required={key!=='phone'} minLength={key==='password'?8:undefined} value={form[key]} onChange={e=>setForm({...form,[key]:e.target.value})}/>)}<button className="btn btn-primary" disabled={busy}>Tạo tài khoản nhân viên</button></form></>;
}
