import React, { useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { scanApi } from '../services/api';
import { ApiError } from '../types';
import { PageContainer } from '../components/layout';
import {
  UploadCloud,
  Image as ImageIcon,
  AlertCircle,
  CheckCircle,
  Scan,
  X,
  FileCheck,
  AlertTriangle,
} from 'lucide-react';

const MAX_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

export const NewScanPage: React.FC = () => {
  const { language, t } = useLanguage();
  const navigate = useNavigate();

  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [organ, setOrgan] = useState<'FRUIT' | 'LEAF'>('FRUIT');
  const [plotId, setPlotId] = useState<string>('');

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [isDragOver, setIsDragOver] = useState(false);

  const fileInputRef = useRef<HTMLInputElement>(null);

  const validateAndSetFile = (file: File) => {
    setErrorMsg(null);
    if (!ALLOWED_TYPES.includes(file.type)) {
      setErrorMsg(
        language === 'mr'
          ? 'असमर्थित फॉरमॅट: केवळ JPEG, PNG किंवा WebP छायाचित्रे समर्थित आहेत.'
          : 'Unsupported format. Only JPEG, PNG, and WebP images are supported.'
      );
      return;
    }

    if (file.size > MAX_SIZE_BYTES) {
      setErrorMsg(
        language === 'mr'
          ? 'छायाचित्र आकार मर्यादा: कमाल १० MB आकार अनुज्ञेय आहे.'
          : 'Image exceeds maximum 10 MB file size limit.'
      );
      return;
    }

    setSelectedFile(file);
    const url = URL.createObjectURL(file);
    setPreviewUrl(url);
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      validateAndSetFile(e.target.files[0]);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setIsDragOver(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      validateAndSetFile(e.dataTransfer.files[0]);
    }
  };

  const handleClear = () => {
    setSelectedFile(null);
    if (previewUrl) {
      URL.revokeObjectURL(previewUrl);
    }
    setPreviewUrl(null);
    setErrorMsg(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFile || isSubmitting) return;

    setIsSubmitting(true);
    setErrorMsg(null);

    const formData = new FormData();
    formData.append('file', selectedFile);
    formData.append('organ', organ);
    if (plotId.trim()) {
      formData.append('plot_id', plotId.trim());
    }

    try {
      const result = await scanApi.uploadScan(formData, language);
      navigate(`/scans/${result.scanId}`);
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(
        apiErr.message ||
          (language === 'mr'
            ? 'स्कॅन प्रक्रिया अयशस्वी. कृपया पुन्हा प्रयत्न करा.'
            : 'Scan analysis failed. Please try again or verify system connectivity.')
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <PageContainer maxWidth={820}>
      <div style={{ textAlign: 'center', marginBottom: '2rem' }}>
        <h1 style={{ fontSize: '1.85rem', marginBottom: '0.5rem' }}>{t('newScan')}</h1>
        <p style={{ color: 'var(--neutral-400)', fontSize: '0.95rem' }}>
          {language === 'mr'
            ? 'डाळिंबाच्या फळाचे किंवा पानाचे सुस्पष्ट छायाचित्र अपलोड करा'
            : 'Upload a clear field photo of pomegranate fruit or foliage for diagnostic assessment'}
        </p>
      </div>

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertCircle size={20} style={{ flexShrink: 0, marginTop: '2px' }} />
          <span>{errorMsg}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="card" style={{ padding: '2rem' }}>
        {/* Drag and Drop Zone */}
        <div
          onDragOver={(e) => {
            e.preventDefault();
            setIsDragOver(true);
          }}
          onDragLeave={() => setIsDragOver(false)}
          onDrop={handleDrop}
          onClick={() => !previewUrl && fileInputRef.current?.click()}
          style={{
            border: `2px dashed ${isDragOver ? 'var(--color-forest)' : 'rgba(37, 53, 42, 0.2)'}`,
            borderRadius: '14px',
            backgroundColor: isDragOver ? 'var(--success-bg)' : '#FAF8F2',
            padding: previewUrl ? '1.5rem' : '3.5rem 1.5rem',
            textAlign: 'center',
            cursor: previewUrl ? 'default' : 'pointer',
            transition: 'all 0.2s ease',
            marginBottom: '1.75rem',
            position: 'relative',
          }}
        >
          <input
            ref={fileInputRef}
            type="file"
            accept=".jpg,.jpeg,.png,.webp"
            onChange={handleFileChange}
            style={{ display: 'none' }}
          />

          {previewUrl ? (
            <div>
              <div style={{ position: 'relative', display: 'inline-block', maxWidth: '100%' }}>
                <img
                  src={previewUrl}
                  alt="Scan Preview"
                  style={{
                    maxHeight: '340px',
                    maxWidth: '100%',
                    borderRadius: '10px',
                    boxShadow: 'var(--shadow-md)',
                    objectFit: 'contain',
                    border: '1px solid rgba(37, 53, 42, 0.1)',
                  }}
                />
                {!isSubmitting && (
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleClear();
                    }}
                    style={{
                      position: 'absolute',
                      top: '-10px',
                      right: '-10px',
                      backgroundColor: 'var(--danger)',
                      color: '#ffffff',
                      border: 'none',
                      borderRadius: '50%',
                      width: '30px',
                      height: '30px',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      cursor: 'pointer',
                      boxShadow: '0 2px 6px rgba(0,0,0,0.2)',
                    }}
                    title="Remove image"
                  >
                    <X size={16} />
                  </button>
                )}
              </div>
              <div style={{ marginTop: '0.85rem', fontSize: '0.85rem', color: 'var(--color-text-muted)' }}>
                <strong>{selectedFile?.name}</strong> ({(selectedFile!.size / (1024 * 1024)).toFixed(2)} MB)
              </div>
            </div>
          ) : (
            <div>
              <div style={{
                backgroundColor: 'var(--success-bg)',
                border: '1.5px solid var(--success-border)',
                width: '68px',
                height: '68px',
                borderRadius: '50%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                margin: '0 auto 1.25rem',
                boxShadow: '0 2px 10px rgba(43, 122, 75, 0.15)',
              }}>
                <UploadCloud size={32} color="var(--color-forest)" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.4rem', color: 'var(--color-forest)', fontWeight: 700 }}>
                {t('dragDropText')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)' }}>
                {t('supportedFormats')}
              </p>
            </div>
          )}
        </div>

        {/* Scan Metadata Inputs */}
        <div className="grid grid-cols-2" style={{ marginBottom: '1.75rem' }}>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label" htmlFor="organSelect">
              {language === 'mr' ? 'तपासलेला भाग (अंग)' : 'Plant Organ'}
            </label>
            <select
              id="organSelect"
              className="form-select"
              value={organ}
              onChange={(e) => setOrgan(e.target.value as 'FRUIT' | 'LEAF')}
              disabled={isSubmitting}
            >
              <option value="FRUIT">{language === 'mr' ? 'डाळिंब फळ (Fruit)' : 'Pomegranate Fruit'}</option>
              <option value="LEAF">{language === 'mr' ? 'डाळिंब पान (Leaf)' : 'Pomegranate Leaf'}</option>
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label" htmlFor="plotId">
              {language === 'mr' ? 'प्लॉट किंवा झाड क्रमांक (पर्यायी)' : 'Plot or Tree Identifier (Optional)'}
            </label>
            <input
              id="plotId"
              type="text"
              className="form-input"
              placeholder={language === 'mr' ? 'उदा. Plot-A / झाड-१२' : 'e.g. Orchard Plot-4'}
              value={plotId}
              onChange={(e) => setPlotId(e.target.value)}
              disabled={isSubmitting}
            />
          </div>
        </div>

        {/* Advisory Warning */}
        <div style={{
          backgroundColor: 'var(--info-bg)',
          border: '1px solid var(--info-border)',
          borderRadius: '8px',
          padding: '0.85rem 1rem',
          marginBottom: '1.75rem',
          display: 'flex',
          alignItems: 'center',
          gap: '0.75rem',
          fontSize: '0.85rem',
          color: '#7dd3fc',
        }}>
          <FileCheck size={18} style={{ flexShrink: 0 }} />
          <span>
            {language === 'mr'
              ? 'अपलोड केलेले छायाचित्र सुरक्षितपणे रोग निदानासाठी तपासले जाते.'
              : 'Uploaded image is evaluated securely against verified disease symptom patterns.'}
          </span>
        </div>

        {/* Submit Button */}
        <button
          type="submit"
          className="btn btn-primary"
          style={{ width: '100%', padding: '0.9rem', fontSize: '1.05rem' }}
          disabled={!selectedFile || isSubmitting}
        >
          {isSubmitting ? (
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
              <div style={{
                width: '18px',
                height: '18px',
                border: '2px solid rgba(255,255,255,0.4)',
                borderTop: '2px solid #ffffff',
                borderRadius: '50%',
                animation: 'spin 1s linear infinite',
              }} />
              <span>{t('analyzing')}</span>
            </div>
          ) : (
            <>
              <Scan size={20} /> {t('startScan')}
            </>
          )}
        </button>
      </form>
    </PageContainer>
  );
};
