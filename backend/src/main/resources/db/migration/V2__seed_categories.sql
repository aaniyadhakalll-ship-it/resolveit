-- Reference data every installation needs (not demo data).
INSERT INTO incident_categories (name, description, kind) VALUES
    ('Hardware',       'Laptops, monitors, printers, phones and other devices', 'HARDWARE'),
    ('Software',       'Installing, updating or fixing applications',            'SOFTWARE'),
    ('Network',        'Wi-Fi, VPN, internet and connectivity problems',         'NETWORK'),
    ('Account Access', 'Logins, passwords, MFA and permissions',                 'ACCOUNT_ACCESS'),
    ('Security',       'Phishing, malware, suspicious activity, data exposure',  'SECURITY'),
    ('System Outage',  'A shared system or service is down',                     'SYSTEM_OUTAGE');
