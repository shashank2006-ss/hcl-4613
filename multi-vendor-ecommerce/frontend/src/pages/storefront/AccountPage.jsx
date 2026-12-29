import { useEffect, useState } from 'react';
import { userApi } from '../../api/userApi';
import { engagementApi } from '../../api/engagementApi';
import { useAuth } from '../../context/AuthContext';

export default function AccountPage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState({ firstName: '', lastName: '', phone: user?.phoneNumber || '' });
  const [notifications, setNotifications] = useState([]);
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const loadNotifications = () => {
    engagementApi.getNotifications().then((p) => setNotifications(p.content || [])).catch(() => {});
  };

  useEffect(() => {
    userApi.getProfile().then((p) => setProfile({
      firstName: p.firstName || '', lastName: p.lastName || '', phone: p.phone || '',
    })).catch(() => {
      // 404 is expected on first visit before saving profile
    });
    loadNotifications();
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await userApi.saveProfile(profile);
      setMsg('Profile saved!');
    } catch (err) {
      setError(err.message);
    }
  };

  const handleMarkRead = async (id) => {
    await engagementApi.markRead(id);
    loadNotifications();
  };

  const handleMarkAll = async () => {
    await engagementApi.markAllRead();
    loadNotifications();
  };

  return (
    <div className="grid gap-8 lg:grid-cols-2">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-xl font-bold text-slate-900">My Profile</h2>
        {msg && <div className="mt-3 rounded-lg bg-emerald-50 p-2.5 text-sm text-emerald-700">{msg}</div>}
        {error && <div className="mt-3 rounded-lg bg-red-50 p-2.5 text-sm text-red-700">{error}</div>}

        <form onSubmit={handleSaveProfile} className="mt-4 space-y-4">
          <input required placeholder="First Name" value={profile.firstName} onChange={(e) => setProfile({ ...profile, firstName: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input required placeholder="Last Name" value={profile.lastName} onChange={(e) => setProfile({ ...profile, lastName: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <input placeholder="Phone" value={profile.phone} onChange={(e) => setProfile({ ...profile, phone: e.target.value })} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <button className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
            Save Profile
          </button>
        </form>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900">Notifications</h2>
          <button onClick={handleMarkAll} className="text-xs font-semibold text-indigo-600 hover:underline">
            Mark all read
          </button>
        </div>

        <div className="mt-4 space-y-3">
          {notifications.length === 0 ? (
            <p className="text-sm text-slate-500">No notifications yet.</p>
          ) : (
            notifications.map((n) => (
              <div
                key={n.id}
                className={`rounded-xl border p-3 ${n.read ? 'border-slate-200 bg-white' : 'border-indigo-200 bg-indigo-50/50'}`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">{n.subject}</p>
                    <p className="mt-0.5 text-xs text-slate-600">{n.message}</p>
                  </div>
                  {!n.read && (
                    <button
                      onClick={() => handleMarkRead(n.id)}
                      className="shrink-0 rounded bg-indigo-600 px-2 py-1 text-xs font-medium text-white"
                    >
                      Read
                    </button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}