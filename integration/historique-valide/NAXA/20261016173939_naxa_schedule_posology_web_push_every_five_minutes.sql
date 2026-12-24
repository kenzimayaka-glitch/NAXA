
select vault.create_secret('b28200950ea5e4ca03c30afeccd40187ce951772768757813e047d9307bc1a05d33194fca0394434bd9ae989bfe12303', 'naxa_posology_cron_secret', 'Bearer secret for the NAXA Vercel posology push cron endpoint')
where not exists (select 1 from vault.secrets where name = 'naxa_posology_cron_secret');

select cron.schedule(
  'naxa-posology-web-push-every-five-minutes',
  '*/5 * * * *',
  $job$
    select net.http_get(
      url := 'https://naxa-naxa3.vercel.app/api/cron/posologie',
      headers := jsonb_build_object(
        'Authorization',
        'Bearer ' || (select decrypted_secret from vault.decrypted_secrets where name = 'naxa_posology_cron_secret')
      )
    );
  $job$
);
