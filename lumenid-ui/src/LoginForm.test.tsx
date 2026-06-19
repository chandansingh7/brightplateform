import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { LoginForm } from './LoginForm';

describe('LoginForm', () => {
  it('submits email and password', async () => {
    const onPasswordSubmit = vi.fn().mockResolvedValue(undefined);
    render(<LoginForm onPasswordSubmit={onPasswordSubmit} />);

    await userEvent.type(screen.getByLabelText('Email'), 'dev@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'secret');
    await userEvent.click(screen.getByRole('button', { name: 'Continue with password' }));

    expect(onPasswordSubmit).toHaveBeenCalledWith('dev@example.com', 'secret');
  });

  it('renders branding title', () => {
    render(
      <LoginForm
        branding={{ pageTitle: 'Sign in to Acme' }}
        onPasswordSubmit={vi.fn()}
      />
    );

    expect(screen.getByRole('heading', { name: 'Sign in to Acme' })).toBeTruthy();
  });
});
