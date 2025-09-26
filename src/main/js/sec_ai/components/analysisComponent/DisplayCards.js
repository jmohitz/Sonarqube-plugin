import React from 'react'

const PLUGINKEY = "secai"


export default function DisplayCards({data}) {

  return (
    <div style={{...styles.card, backgroundColor: data.backgroundColor}}>
      <div style={styles.iconContainer}>
        <img src={`/static/${PLUGINKEY}/${data.imagePath}`} alt="icon" style={styles.icon} />
      </div>
      <div style={styles.textContainer}>
        <h3 style={styles.title}>{data.title}</h3>
        <p style={styles.description}>
          Generates report about your source code analysis
        </p>
      </div>
    </div>
  )
};

const styles = {
  card: {
    display: 'flex',
    flexDirection: 'column',
    alignItems: 'center',
    borderRadius: '10px',
    paddingTop: '20px',
    width: '200px',
    boxShadow: '0 4px 6px rgba(0, 0, 0, 0.1)',
    fontFamily: 'Arial, sans-serif',
    border: '1px solid black',
    select: 'none',

  },
  iconContainer: {
    backgroundColor: 'white',
    borderRadius: '50%',
    padding: '10px',
    marginBottom: '10px',
  },
  icon: {
    fontSize: '24px',
    color: '#000',
  },
  textContainer: {
    textAlign: 'center',
  },
  title: {
    margin: '10px 0 5px',
    fontSize: '18px',
    color: '#333',
  },
  description: {
    margin: 0,
    fontSize: '14px',
    color: '#555',
    backgroundColor: 'white',
    paddingTop: '15px',
    paddingBottom: '15px',
    paddinInline: '10px',
    borderTop: '2px solid black',
    borderRadius: '10px',
  },
};
