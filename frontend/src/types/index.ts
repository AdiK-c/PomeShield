export type UserRole = 'ROLE_FARMER' | 'ROLE_EXPERT' | 'ROLE_ADMIN' | 'ROLE_SELLER';

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  fullName: string;
  phoneNumber?: string;
  preferredLanguage?: 'en' | 'mr';
  role: UserRole;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInHours: number;
  user: UserProfile;
}

export interface PredictionSummary {
  xgboostClass?: string;
  xgboostConfidence?: number;
  xgboostProbabilities?: Record<string, number>;
  ridgeClass?: string;
  ridgeConfidence?: number;
  ridgeDecisionScores?: Record<string, number>;
  modelsAgreed?: boolean;
  finalDiagnosis?: string;
  decisionStatus?: 'PREDICTION_ACCEPTED' | 'REVIEW_REQUIRED' | string;
  reviewRequired?: boolean;
  uncertaintyReason?: string;
}

export interface SeveritySummary {
  status: 'SEVERITY_UNAVAILABLE' | 'MANUAL_EXPERT_ESTIMATE' | string;
  affectedPercentage?: number | null;
  severityGrade?: string;
  assessmentMethod?: 'UNAVAILABLE' | 'MANUAL_VISUAL_ESTIMATE' | string;
  reviewerName?: string;
  affectedRegions?: string;
  notes?: string;
}

export interface AdvisorySummary {
  status?: string;
  diseaseId?: string;
  commonName?: string;
  symptoms?: string;
  sourceOrganization?: string;
}

export interface ScanResponse {
  scanId: number;
  status: string;
  organType: 'FRUIT' | 'LEAF' | string;
  plotIdentifier?: string;
  scannedAt: string;
  imagePath?: string;
  predictions?: PredictionSummary;
  severity?: SeveritySummary;
  advisory?: AdvisorySummary;
  warnings?: string[];
  reviewId?: number | null;
}

export interface ReviewCase {
  reviewId: number;
  scanId: number;
  expertId?: number;
  expertName?: string;
  verifiedDiseaseClass?: string;
  reviewStatus: 'PENDING' | 'APPROVED' | 'CORRECTED' | 'REJECTED';
  expertComments?: string;
  reviewedAt?: string;
  originalPredictedClass?: string;
  modelsAgreed?: boolean;
  uncertaintyReason?: string;
  severityGrade?: string;
  estimatedAffectedPercentage?: number;
  affectedRegions?: string;
}

export interface UpdateReviewPayload {
  reviewStatus: 'APPROVED' | 'CORRECTED' | 'REJECTED';
  verifiedDiseaseClass: string;
  expertComments?: string;
  severityGrade?: string;
  estimatedAffectedPercentage?: number;
  affectedRegions?: string;
}

export interface AdvisorySource {
  title?: string;
  organization?: string;
  url?: string;
  publicationDate?: string;
  accessDate?: string;
}

export interface AdvisoryDetails {
  diseaseId: string;
  language: 'en' | 'mr';
  commonName: string;
  causalOrganism?: string;
  symptoms: string;
  conditionsFavoring?: string;
  preventiveMeasures: string;
  culturalPractices: string;
  managementGuidance: string;
  monitoringGuidance: string;
  whenToConsultExpert?: string;
  source?: AdvisorySource;
  reviewStatus?: string;
  lastReviewedDate?: string;
  disclaimer?: string;
}

export interface Capabilities {
  serviceName: string;
  version: string;
  acceptedImageTypes: string[];
  maxUploadSizeMb: number;
  supportedClasses: string[];
  supportedLanguages: string[];
  aiServiceHealthy: boolean;
  modelMetadata?: Record<string, unknown>;
  explicitLimitations: string[];
}

export interface ExplainResponse {
  request_id?: string;
  explanation_method?: string;
  explanation_status?: string;
  target_class?: string;
  gradcam_heatmap_base64?: string;
  important_limitations?: string[];
}

export interface ApiError {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  path?: string;
  requestId?: string;
  details?: string[];
}

export type NotificationCategory =
  | 'SYSTEM'
  | 'SCAN_RESULT'
  | 'DISEASE_ALERT'
  | 'TREATMENT'
  | 'EXPERT_REVIEW'
  | 'MARKETPLACE'
  | 'ORDER'
  | 'PAYMENT'
  | 'ACCOUNT'
  | 'SECURITY';

export interface NotificationItem {
  id: number;
  userId: number;
  recipientRole?: string;
  eventType: string;
  title: string;
  message: string;
  category: NotificationCategory | string;
  deepLink?: string | null;
  relatedEntityType?: string | null;
  relatedEntityId?: number | null;
  isRead: boolean;
  createdAt: string;
  readAt?: string | null;
}

export interface NotificationPreferences {
  inAppEnabled: boolean;
  emailEnabled: boolean;
  smsEnabled: boolean;
  pushEnabled: boolean;
  scanAlertsEnabled: boolean;
  treatmentAlertsEnabled: boolean;
  orderAlertsEnabled: boolean;
  paymentAlertsEnabled: boolean;
  systemAlertsEnabled: boolean;
}

export interface PushSubscriptionPayload {
  endpoint: string;
  p256dhKey: string;
  authKey: string;
  userAgent?: string;
}

export interface PagedNotificationsResponse {
  content: NotificationItem[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
