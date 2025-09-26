import React, { useState } from 'react';
import '../styles/styles.css';
import DisplayCards from './analysisComponent/DisplayCards.js';
import carddata from '../../../resources/static/web/introcard.js';
import loader from '../../../resources/static/web/loading.json';
import Lottie from 'react-lottie';

export default function secAIcomponent() {

  const [output, setOutput] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  
  const _startAnalysis = () => {
    setIsLoading(true);
    const eventSource = new EventSource('/api/secai/triggerAnalysis');

    eventSource.onmessage = (event) => {

      const parts = event.data.split(' - ');
      const processedMessage = parts.length > 1 ? parts.slice(1).join(' - ') : event.data;

      setOutput(processedMessage);

      if (event.data.includes('Analysis completed')) {
        eventSource.close(); // Close the connection after the analysis is complete
        setIsLoading(false);
      }
    };

    // Handle errors
    eventSource.onerror = (error) => {
      console.error('EventSource error:', error);
      eventSource.close(); // Ensure connection is closed on error
      setIsLoading(false);
    };
  };

  /*
  const _startAnalysis = async (e) => {
setIsLoading(true);

  if (!event.target.files || event.target.files.length === 0) {
    console.error("No file selected");
    setOutput("Error: No file selected.");
    setIsLoading(false);
    return;
  }

  const file = event.target.files[0];

  // Read file content
  const reader = new FileReader();
  reader.onload = async (e) => {
    try {
      const jsonData = JSON.parse(e.target.result); // Parse JSON from file

      // Prepare JSON payload
      const requestData = {
        json_file: jsonData, // Send the JSON content instead of file
        code: "console.log('Hello, World!');" // Replace with actual code
      };

      // Send JSON data to Flask API
      const response = await fetch("http://192.168.86.31:8000/aifix", {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify(requestData)
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(`HTTP error! Status: ${response.status} - ${errorText}`);
      }

      const responseData = await response.json();
      console.log("Response:", responseData);
      setOutput(JSON.stringify(responseData, null, 2));
    } catch (error) {
      console.error("Error reading JSON file:", error);
      setOutput(`Error: ${error.message}`);
    } finally {
      setIsLoading(false);
    }
  };

  // Read file as text
  reader.readAsText(file);
  };
  */

  return (
    <main>
      <div className="container">
        <div className='heading'>SecAI</div>
        <div className="row">
          “Your Intelligent Security Assistant for Code Analysis”
        </div>

        {
          isLoading ? (
            <div className="loading-screen">
              {/* Loader image */}
              <Lottie options={{ animationData: loader }} height={250} width={250} />
              {/* Static text */}
              <h2>Analysing...</h2>
              {/* Live log output */}
              <div className="output">
                In Progress <pre>{output}</pre>
              </div>
            </div>
          ) : (
            <div className='content'>
              <div className="message">
                SecAI helps you detect cryptographic API misuses and enhance code security. By leveraging advanced analysis and the power of AI, it pinpoints errors and provides fixes for a smoother development experience.
              </div>

              <div className="button">
                <button onClick={_startAnalysis}>
                  Start Analysis
                </button>
              </div>
              <div className="info">
                <div className="info_heading">
                  Key Features
                </div>
                <div className="cards">
                  {
                    carddata.map((data, index) => {
                      return <DisplayCards key={index} data={data} />
                    })
                  }
                </div>
              </div>
            </div>
          )}
      </div>
    </main >
  );
}
