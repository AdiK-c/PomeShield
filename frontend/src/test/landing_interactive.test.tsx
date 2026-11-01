import { describe, it, expect } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { LandingPage } from '../pages/LandingPage';

describe('Landing Page & Interactive Simulator Tests', () => {
  const renderLandingPage = () => {
    return render(
      <BrowserRouter>
        <LanguageProvider>
          <AuthProvider>
            <LandingPage />
          </AuthProvider>
        </LanguageProvider>
      </BrowserRouter>
    );
  };

  it('renders hero headline, editorial storytelling, and primary CTAs', () => {
    renderLandingPage();

    expect(screen.getByText(/See the Signs\. Protect the Harvest\./i)).toBeInTheDocument();
    expect(screen.getByText(/ICAR-NRCP Grounded Platform/i)).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: /Analyze a Leaf/i }).length).toBeGreaterThan(0);
    expect(screen.getByRole('link', { name: /Explore Disease Library/i })).toBeInTheDocument();
  });

  it('allows switching between sample disease classes in hero showcase', async () => {
    renderLandingPage();

    // Default active case is Bacterial Blight
    expect(screen.getAllByText(/Bacterial Blight \(Telya\)/i).length).toBeGreaterThan(0);
    expect(screen.getByText('94.2%')).toBeInTheDocument();
    expect(screen.getByText('+1.84')).toBeInTheDocument();

    // Switch to Anthracnose button
    const anthracnoseButtons = screen.getAllByRole('button', { name: /Anthracnose/i });
    fireEvent.click(anthracnoseButtons[0]);

    await waitFor(() => {
      expect(screen.getAllByText('88.7%').length).toBeGreaterThan(0);
      expect(screen.getAllByText('+1.42').length).toBeGreaterThan(0);
    });
  });

  it('toggles Grad-CAM heatmap view and executes interactive simulator', async () => {
    renderLandingPage();

    // Toggle Grad-CAM in hero
    const toggleButtons = screen.getAllByRole('button', { name: /Grad-CAM Saliency|Grad-CAM/i });
    fireEvent.click(toggleButtons[0]);
    expect(screen.getAllByText(/Original Image/i).length).toBeGreaterThan(0);

    // Find and trigger Run Simulation in the simulator section
    const runSimBtn = screen.getByRole('button', { name: /Run Diagnostic Simulation/i });
    expect(runSimBtn).toBeInTheDocument();

    fireEvent.click(runSimBtn);

    // After animation steps, results should be visible
    await waitFor(
      () => {
        expect(screen.getByText(/Live Inference Output/i)).toBeInTheDocument();
      },
      { timeout: 3000 }
    );
  });
});
