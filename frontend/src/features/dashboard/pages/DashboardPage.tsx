import { useAuthStore } from '../../auth/store/authStore';

export default function DashboardPage() {
  const greetingName = useAuthStore((state) => state.greetingName);
  const firstName = useAuthStore((state) => state.user?.firstName);

  return (
    <div style={{ padding: '2rem' }}>
      <h1>Welcome, {greetingName || firstName || 'there'}!</h1>
      <p>Finance overview will be here.</p>
    </div>
  );
}
