import { createApp } from './app.js';
import { loadConfig } from './config.js';
import { createFirebaseServices } from './firebaseAdmin.js';

const config = loadConfig();
const firebase = createFirebaseServices(config);
const app = createApp({ config, firebase });

app.listen(config.port, () => {
  console.log(
    JSON.stringify({
      event: 'pnp_pay_backend_started',
      port: config.port,
      firebaseProjectId: config.firebaseProjectId,
      firestoreDatabaseId: config.firestoreDatabaseId,
      pspConfigured: Boolean(config.razorpay.configured || config.cashfree.configured),
    }),
  );
});
