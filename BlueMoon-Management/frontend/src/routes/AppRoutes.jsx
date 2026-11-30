import {Routes,Route,Navigate} from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import MainLayout from '../components/layout/MainLayout';
import Login from '../pages/auth/Login';
import Register from '../pages/auth/Register';
import Profile from '../pages/auth/Profile';
import ChangePassword from '../pages/auth/ChangePassword';
import HouseholdMemberList from '../pages/household-members/HouseholdMemberList';
export default function AppRoutes(){return <Routes><Route path="/login" element={<Login/>}/><Route element={<ProtectedRoute/>}><Route element={<MainLayout/>}><Route path="/members" element={<HouseholdMemberList/>}/><Route path="/profile" element={<Profile/>}/><Route path="/register" element={<Register/>}/><Route path="/change-password" element={<ChangePassword/>}/></Route></Route><Route path="*" element={<Navigate to="/members" replace/>}/></Routes>;}
