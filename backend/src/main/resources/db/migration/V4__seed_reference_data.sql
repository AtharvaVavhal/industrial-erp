-- Real, standard reference data only. No sample items, customers or suppliers.

INSERT INTO country (name) VALUES ('India');

INSERT INTO state (country_id, name)
SELECT c.id, s.name FROM country c
JOIN (VALUES
  ROW('Andhra Pradesh'), ROW('Arunachal Pradesh'), ROW('Assam'), ROW('Bihar'), ROW('Chhattisgarh'),
  ROW('Goa'), ROW('Gujarat'), ROW('Haryana'), ROW('Himachal Pradesh'), ROW('Jharkhand'),
  ROW('Karnataka'), ROW('Kerala'), ROW('Madhya Pradesh'), ROW('Maharashtra'), ROW('Manipur'),
  ROW('Meghalaya'), ROW('Mizoram'), ROW('Nagaland'), ROW('Odisha'), ROW('Punjab'),
  ROW('Rajasthan'), ROW('Sikkim'), ROW('Tamil Nadu'), ROW('Telangana'), ROW('Tripura'),
  ROW('Uttar Pradesh'), ROW('Uttarakhand'), ROW('West Bengal'),
  ROW('Andaman and Nicobar Islands'), ROW('Chandigarh'),
  ROW('Dadra and Nagar Haveli and Daman and Diu'), ROW('Delhi'), ROW('Jammu and Kashmir'),
  ROW('Ladakh'), ROW('Lakshadweep'), ROW('Puducherry')
) AS s (name)
WHERE c.name = 'India';

INSERT INTO unit (name) VALUES
  ('Nos'), ('Kg'), ('Gram'), ('Tonne'), ('Metre'), ('Millimetre'),
  ('Square Metre'), ('Litre'), ('Set'), ('Box');
