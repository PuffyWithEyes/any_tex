CREATE USER texuser WITH PASSWORD 'texpassword';
CREATE DATABASE tex_compiler OWNER texuser;
GRANT ALL PRIVILEGES ON DATABASE tex_compiler TO texuser;