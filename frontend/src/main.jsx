import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import './index.css'
import './tema.css'
import App from './App.jsx'
import EsperaServidor from './components/EsperaServidor.jsx'
import { Provider } from "react-redux";
import { PersistGate } from 'redux-persist/integration/react';
import { store, persistor } from "./redux/Store.js";

createRoot(document.getElementById('root')).render(
    <Provider store={store}>
      <PersistGate loading={null} persistor={persistor}>
        <BrowserRouter>
          <EsperaServidor>
            <App />
          </EsperaServidor>
        </BrowserRouter>
      </PersistGate>
    </Provider>,
)
