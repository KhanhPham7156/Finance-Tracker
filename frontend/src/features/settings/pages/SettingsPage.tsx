import { ActiveSessionsCard } from '../components/ActiveSessionsCard';
import { ChangePasswordForm } from '../components/ChangePasswordForm';
import { ProfileForm } from '../components/ProfileForm';

export function SettingsPage() {
  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div className="space-y-1">
        <h2 className="text-xl font-semibold tracking-tight text-foreground">
          Account Settings
        </h2>
        <p className="text-sm text-muted-foreground">
          Manage your personal details, appearance, password, and active device sessions.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-12 xl:items-start">
        <section aria-label="Profile and appearance" className="xl:col-span-7">
          <ProfileForm />
        </section>

        <section aria-label="Security and password" className="xl:col-span-5">
          <ChangePasswordForm />
        </section>
      </div>

      <section aria-label="Active sessions">
        <ActiveSessionsCard />
      </section>
    </div>
  );
}
