import {useState} from 'react';
import Input from '../../components/common/Input';
import useAuth from '../../hooks/useAuth';
import {changePassword} from '../../services/authService';
import {errorText} from '../../services/api';
export default function ChangePassword(){const {logout}=useAuth();const [form,setForm]=useState({oldPassword:'',newPassword:'',confirm:''}),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 async function submit(e){e.preventDefault();setError('');if(form.newPassword!==form.confirm){setError('Mật khẩu xác nhận không khớp.');return;}setBusy(true);try{await changePassword({oldPassword:form.oldPassword,newPassword:form.newPassword});alert('Đổi mật khẩu thành công. Vui lòng đăng nhập lại.');logout();}catch(e){setError(errorText(e));}finally{setBusy(false);}}
 return <><h1>Đổi mật khẩu</h1><form className="card p-4 form-card" onSubmit={submit}>{error&&<div className="alert alert-danger">{error}</div>}{[['oldPassword','Mật khẩu hiện tại'],['newPassword','Mật khẩu mới'],['confirm','Xác nhận mật khẩu mới']].map(([key,label])=><Input key={key} label={label} type="password" autoComplete={key==='oldPassword'?'current-password':'new-password'} required minLength={key==='oldPassword'?undefined:8} value={form[key]} onChange={e=>setForm({...form,[key]:e.target.value})}/>)}<button className="btn btn-primary" disabled={busy}>Đổi mật khẩu</button></form></>;
}
