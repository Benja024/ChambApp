package cl.misdias.app;

import android.app.job.*;

/** Sincroniza en segundo plano, cuando Android lo permite. */
public class Tarea extends JobService {
  @Override public boolean onStartJob(final JobParameters p) {
    Nube.sincronizar(this, null, new Runnable() { @Override public void run() { jobFinished(p, false); } });
    return true;
  }
  @Override public boolean onStopJob(JobParameters p) { return true; }
}
