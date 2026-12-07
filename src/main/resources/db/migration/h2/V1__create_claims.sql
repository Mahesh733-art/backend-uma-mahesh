CREATE TABLE claims (
    id UUID PRIMARY KEY,
    claim_number VARCHAR(40) NOT NULL UNIQUE,
    claimant_name VARCHAR(120) NOT NULL,
    claimant_email VARCHAR(254) NOT NULL,
    market VARCHAR(2) NOT NULL CHECK (market IN ('AU', 'HK', 'MY', 'NZ', 'SG', 'TH')),
    claim_type VARCHAR(20) NOT NULL CHECK (claim_type IN ('MOTOR', 'PROPERTY')),
    status VARCHAR(30) NOT NULL CHECK (status IN (
        'SUBMITTED', 'IN_REVIEW', 'AWAITING_INFORMATION', 'APPROVED', 'REJECTED', 'SETTLED'
    )),
    incident_date DATE NOT NULL,
    incident_description VARCHAR(2000) NOT NULL,
    assigned_officer VARCHAR(120),
    currency VARCHAR(3) NOT NULL,
    estimated_liability NUMERIC(19, 4) NOT NULL CHECK (estimated_liability >= 0),
    settlement_amount NUMERIC(19, 4),
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);

CREATE INDEX idx_claims_status_submitted ON claims (status, submitted_at);
CREATE INDEX idx_claims_market_status ON claims (market, status);
CREATE INDEX idx_claims_officer_status ON claims (assigned_officer, status);

CREATE TABLE claim_activities (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id),
    activity_type VARCHAR(30) NOT NULL CHECK (activity_type IN (
        'SUBMITTED', 'ASSIGNED', 'REVIEW_STARTED', 'INFORMATION_REQUESTED',
        'INFORMATION_PROVIDED', 'APPROVED', 'REJECTED', 'SETTLED'
    )),
    actor VARCHAR(120) NOT NULL,
    details VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_claim_activities_claim_created ON claim_activities (claim_id, created_at);
