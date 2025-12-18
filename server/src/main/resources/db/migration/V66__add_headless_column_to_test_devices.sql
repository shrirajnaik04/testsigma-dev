-- Add headless column to test_devices table
ALTER TABLE `test_devices` ADD COLUMN `headless` tinyint(1) DEFAULT 0;
