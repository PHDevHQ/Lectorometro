package gt.lectorometro.app

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import gt.lectorometro.app.data.Repository
import gt.lectorometro.app.data.SchoolDb
import gt.lectorometro.app.platform.ReminderWorker

class LectorApp : Application() {
    val repository by lazy { Repository(SchoolDb.open(this)) }
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(this)
        ReminderWorker.register(this)
    }
}
