import { Shield } from 'lucide-react';
import { Card, EmptyState } from '@/components/ui';

export function AdminPage() {
  return (
    <section className="space-y-6">
      <Card>
        <EmptyState
          icon={<Shield className="size-6" />}
          title="Admin Console"
          description="User management, system accounts, and default category administration will be wired here in Task 10."
        />
      </Card>
    </section>
  );
}
