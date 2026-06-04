CREATE TABLE IF NOT EXISTS appointment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_user_id BIGINT NULL,
    username VARCHAR(64) NOT NULL,
    id_card VARCHAR(32) NOT NULL,
    department VARCHAR(64) NOT NULL,
    appointment_date VARCHAR(32) NOT NULL,
    appointment_time VARCHAR(16) NOT NULL,
    doctor_name VARCHAR(64) NULL,
    doctor_user_id BIGINT NULL,
    symptom_note TEXT NULL,
    created_at VARCHAR(32) NULL,
    KEY idx_patient_slot (username, id_card, department, appointment_date, appointment_time),
    KEY idx_doctor_slot (department, appointment_date, appointment_time, doctor_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'appointment' AND COLUMN_NAME = 'patient_user_id'
    ),
    'SELECT 1',
    'ALTER TABLE appointment ADD COLUMN patient_user_id BIGINT NULL AFTER id'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'appointment' AND COLUMN_NAME = 'symptom_note'
    ),
    'SELECT 1',
    'ALTER TABLE appointment ADD COLUMN symptom_note TEXT NULL AFTER doctor_name'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'appointment' AND COLUMN_NAME = 'doctor_user_id'
    ),
    'SELECT 1',
    'ALTER TABLE appointment ADD COLUMN doctor_user_id BIGINT NULL AFTER doctor_name'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(16) NOT NULL,
    display_name VARCHAR(64) NOT NULL,
    memory_id BIGINT NULL,
    created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS patient_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    full_name VARCHAR(64) NULL,
    phone VARCHAR(32) NULL,
    gender VARCHAR(16) NULL,
    age INT NULL,
    id_card VARCHAR(32) NULL,
    emergency_contact VARCHAR(64) NULL,
    blood_type VARCHAR(16) NULL,
    allergies TEXT NULL,
    chronic_conditions TEXT NULL,
    medical_history TEXT NULL,
    current_symptoms TEXT NULL,
    updated_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS doctor_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    full_name VARCHAR(64) NULL,
    schedule_doctor_name VARCHAR(64) NULL,
    department VARCHAR(64) NULL,
    title VARCHAR(64) NULL,
    introduction TEXT NULL,
    updated_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'doctor_profile' AND COLUMN_NAME = 'schedule_doctor_name'
    ),
    'SELECT 1',
    'ALTER TABLE doctor_profile ADD COLUMN schedule_doctor_name VARCHAR(64) NULL AFTER full_name'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS user_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token VARCHAR(128) NOT NULL UNIQUE,
    expires_at VARCHAR(64) NOT NULL,
    created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS medical_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_user_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(512) NOT NULL,
    storage_provider VARCHAR(32) NOT NULL,
    public_id VARCHAR(255) NULL,
    file_type VARCHAR(16) NOT NULL DEFAULT 'IMAGE',
    analysis_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    extracted_text LONGTEXT NULL,
    ai_summary TEXT NULL,
    description TEXT NULL,
    uploaded_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'medical_record' AND COLUMN_NAME = 'file_type'
    ),
    'SELECT 1',
    'ALTER TABLE medical_record ADD COLUMN file_type VARCHAR(16) NOT NULL DEFAULT ''IMAGE'' AFTER public_id'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'medical_record' AND COLUMN_NAME = 'analysis_status'
    ),
    'SELECT 1',
    'ALTER TABLE medical_record ADD COLUMN analysis_status VARCHAR(32) NOT NULL DEFAULT ''PENDING'' AFTER file_type'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'medical_record' AND COLUMN_NAME = 'extracted_text'
    ),
    'SELECT 1',
    'ALTER TABLE medical_record ADD COLUMN extracted_text LONGTEXT NULL AFTER analysis_status'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @stmt = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'medical_record' AND COLUMN_NAME = 'ai_summary'
    ),
    'SELECT 1',
    'ALTER TABLE medical_record ADD COLUMN ai_summary TEXT NULL AFTER extracted_text'
);
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS consultation_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_user_id BIGINT NOT NULL,
    memory_id BIGINT NOT NULL,
    message_role VARCHAR(16) NOT NULL,
    content LONGTEXT NOT NULL,
    created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
