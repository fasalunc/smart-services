CREATE TABLE PROFESSIONAL (
    ID BIGINT AUTO_INCREMENT PRIMARY KEY,
    NAME VARCHAR(50) NOT NULL,
    SERVICE_TYPE VARCHAR(50) NOT NULL,
    LOCATION VARCHAR(100),
    LAT DOUBLE,
    LNG DOUBLE,
    AVAILABLE BOOLEAN
);

INSERT INTO PROFESSIONAL (NAME, SERVICE_TYPE, LOCATION, LAT, LNG, AVAILABLE) VALUES
('Ramesh','plumber','Indiranagar',12.9719,77.6412,true),
('Anita','plumber','Koramangala',12.9352,77.6245,true),
('Suresh','electrician','Jayanagar',12.9250,77.5938,false),
('Kumar','plumber','Hebbal',13.0285,77.5970,true),
('Leela','carpenter','Indiranagar',12.9719,77.6412,true);

CREATE TABLE service_type (
    ID BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(50) NOT NULL
);

INSERT INTO service_type (type) VALUES ('plumber');
INSERT INTO service_type (type) VALUES ('electrician');
INSERT INTO service_type (type) VALUES ('carpenter');
INSERT INTO service_type (type) VALUES ('painter');
INSERT INTO service_type (type) VALUES ('ac technician');
INSERT INTO service_type (type) VALUES ('gardener');
INSERT INTO service_type (type) VALUES ('pest control');
INSERT INTO service_type (type) VALUES ('appliance repair');
